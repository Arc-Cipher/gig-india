package com.gigindia.app.orders.service;

import com.gigindia.app.common.config.RazorpayProperties;
import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.ConflictException;
import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.orders.domain.EscrowStatus;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.OrderStatus;
import com.gigindia.app.orders.domain.Payment;
import com.gigindia.app.orders.domain.PaymentStatus;
import com.gigindia.app.orders.dto.PaymentVerifyRequest;
import com.gigindia.app.orders.dto.RazorpayOrderResponse;
import com.gigindia.app.orders.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Talks to Razorpay directly over REST instead of the razorpay-java SDK.
 * See build-order note: this was a deliberate call to avoid adding an unverified
 * Maven dependency mid-build — swap to the SDK later if the team prefers it.
 *
 * Escrow here is conceptual, not a real held balance: RELEASED just marks the
 * order as payable-out. Actual payout to the freelancer (RazorpayX) is out of
 * scope for the prototype and is mocked.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentService {

    private static final String RAZORPAY_ORDERS_URL = "https://api.razorpay.com/v1/orders";
    private static final String RAZORPAY_PAYMENTS_URL = "https://api.razorpay.com/v1/payments/";
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final PaymentRepository paymentRepository;
    private final RazorpayProperties razorpayProperties;
    private final OrderService orderService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.payments.test-mode:false}")
    private boolean testMode;

    @Transactional
    public RazorpayOrderResponse createRazorpayOrder(Long orderId, Long clientId) {
        GigOrder order = orderService.getEntity(orderId);
        assertOrderClient(order, clientId);
        assertRazorpayKeysConfigured();

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new ConflictException("Order is not awaiting payment");
        }

        Payment existing = paymentRepository.findByOrderId(orderId).orElse(null);
        if (existing != null && existing.getStatus() == PaymentStatus.PAID) {
            throw new ConflictException("This order has already been paid for");
        }

        long amountInPaise = toPaise(order.getAmountInr());

        Map<String, Object> body = new HashMap<>();
        body.put("amount", amountInPaise);
        body.put("currency", "INR");
        body.put("receipt", "order_" + order.getId() + "_" + UUID.randomUUID().toString().substring(0, 8));

        HttpHeaders headers = razorpayAuthHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        JsonNode response;
        try {
            response = restTemplate.exchange(
                    RAZORPAY_ORDERS_URL, HttpMethod.POST, new HttpEntity<>(body, headers), JsonNode.class
            ).getBody();
        } catch (RestClientException ex) {
            throw new BadRequestException("Razorpay order creation failed: " + ex.getMessage());
        }

        if (response == null || !response.hasNonNull("id")) {
            throw new BadRequestException("Razorpay order creation failed");
        }
        String razorpayOrderId = response.get("id").asString();
        if (response.has("amount") && response.get("amount").asLong() != amountInPaise) {
            throw new BadRequestException("Razorpay returned an unexpected order amount");
        }

        Payment payment = existing != null ? existing : new Payment();
        payment.setOrder(order);
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setAmountInr(order.getAmountInr());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        payment.setEscrowStatus(EscrowStatus.NOT_HELD);
        paymentRepository.save(payment);

        return new RazorpayOrderResponse(order.getId(), razorpayOrderId, amountInPaise, "INR",
                razorpayProperties.getKeyId());
    }

    @Transactional
    public void confirmTestPayment(Long orderId, Long clientId) {
        if (!testMode) {
            throw new BadRequestException("Local test payments are disabled");
        }

        GigOrder order = orderService.getEntity(orderId);
        if (!order.getClient().getId().equals(clientId)) {
            throw new UnauthorizedException("Only the client on this order can confirm payment");
        }
        if (order.getStatus() != com.gigindia.app.orders.domain.OrderStatus.PENDING_PAYMENT) {
            throw new ConflictException("Only orders awaiting payment can use test payment");
        }

        Payment payment = paymentRepository.findByOrderId(orderId).orElseGet(Payment::new);
        payment.setOrder(order);
        payment.setRazorpayOrderId("local_test_order_" + orderId);
        payment.setRazorpayPaymentId("local_test_payment_" + UUID.randomUUID());
        payment.setRazorpaySignature("local_test_signature");
        payment.setAmountInr(order.getAmountInr());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.PAID);
        payment.setEscrowStatus(EscrowStatus.HELD);
        paymentRepository.save(payment);

        orderService.markPlaced(orderId);
    }

    /** Called by the frontend right after Razorpay Checkout's success handler fires. */
    @Transactional
    public void verifyAndCapture(Long orderId, Long clientId, PaymentVerifyRequest request) {
        GigOrder order = orderService.getEntity(orderId);
        assertOrderClient(order, clientId);
        assertRazorpayKeysConfigured();

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment record for order: " + orderId));

        if (payment.getStatus() == PaymentStatus.PAID) {
            if (request.getRazorpayPaymentId().equals(payment.getRazorpayPaymentId())) {
                return; // idempotent replay of same verified payment
            }
            throw new ConflictException("This order has already been paid for");
        }

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new ConflictException("Order is not awaiting payment");
        }

        if (!payment.getRazorpayOrderId().equals(request.getRazorpayOrderId())) {
            throw new BadRequestException("Razorpay order id mismatch");
        }

        String payload = request.getRazorpayOrderId() + "|" + request.getRazorpayPaymentId();
        String expectedSignature = hmacSha256Hex(payload, razorpayProperties.getKeySecret());

        if (!constantTimeEquals(expectedSignature, request.getRazorpaySignature())) {
            payment.setStatus(PaymentStatus.FAILED);
            throw new BadRequestException("Payment signature verification failed");
        }

        verifyRemotePaymentMatchesOrder(request.getRazorpayPaymentId(), payment);

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setRazorpaySignature(request.getRazorpaySignature());
        payment.setStatus(PaymentStatus.PAID);
        payment.setEscrowStatus(EscrowStatus.HELD);

        orderService.markPlaced(orderId);
    }

    private void verifyRemotePaymentMatchesOrder(String razorpayPaymentId, Payment payment) {
        JsonNode remotePayment;
        try {
            remotePayment = restTemplate.exchange(
                    RAZORPAY_PAYMENTS_URL + razorpayPaymentId,
                    HttpMethod.GET,
                    new HttpEntity<>(razorpayAuthHeaders()),
                    JsonNode.class
            ).getBody();
        } catch (RestClientException ex) {
            throw new BadRequestException("Could not verify payment with Razorpay: " + ex.getMessage());
        }

        if (remotePayment == null) {
            throw new BadRequestException("Empty payment response from Razorpay");
        }
        String remoteOrderId = remotePayment.path("order_id").asString("");
        long remoteAmount = remotePayment.path("amount").asLong(-1L);
        String remoteCurrency = remotePayment.path("currency").asString("");
        String remoteStatus = remotePayment.path("status").asString("");

        long expectedPaise = toPaise(payment.getAmountInr());
        if (!payment.getRazorpayOrderId().equals(remoteOrderId)) {
            throw new BadRequestException("Razorpay payment order_id mismatch");
        }
        if (remoteAmount != expectedPaise || !payment.getCurrency().equalsIgnoreCase(remoteCurrency)) {
            throw new BadRequestException("Razorpay payment amount or currency mismatch");
        }
        if (!"captured".equalsIgnoreCase(remoteStatus) && !"authorized".equalsIgnoreCase(remoteStatus)) {
            throw new BadRequestException("Razorpay payment is not captured (status=" + remoteStatus + ")");
        }
    }

    @Transactional
    public void handleWebhook(String rawBody, String signatureHeader) {
        handleWebhook(rawBody, signatureHeader, null);
    }

    /**
     * Handles Razorpay webhooks (payment.captured, payment.failed, refund.processed)
     * with constant-time signature checks, event/state deduplication, and failure logging.
     */
    @Transactional
    public void handleWebhook(String rawBody, String signatureHeader, String eventId) {
        if (razorpayProperties.getWebhookSecret() == null || razorpayProperties.getWebhookSecret().isBlank()) {
            log.error("Razorpay webhook rejected: webhook secret is not configured");
            throw new BadRequestException("Webhook secret not configured");
        }
        if (rawBody == null || signatureHeader == null || signatureHeader.isBlank()) {
            log.warn("Razorpay webhook rejected: missing body or X-Razorpay-Signature header (eventId={})", eventId);
            throw new BadRequestException("Missing webhook signature");
        }
        String expected = hmacSha256Hex(rawBody, razorpayProperties.getWebhookSecret());
        if (!constantTimeEquals(expected, signatureHeader)) {
            log.warn("Razorpay webhook rejected: invalid signature (eventId={})", eventId);
            throw new BadRequestException("Invalid webhook signature");
        }

        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String event = root.path("event").asString("");
            JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
            String razorpayOrderId = paymentEntity.path("order_id").asString("");
            String razorpayPaymentId = paymentEntity.path("id").asString("");

            if (razorpayOrderId.isBlank()) {
                log.info("Ignoring Razorpay webhook event={} without order_id (eventId={})", event, eventId);
                return;
            }

            Payment payment = paymentRepository.findByRazorpayOrderId(razorpayOrderId).orElse(null);
            if (payment == null) {
                log.warn("Razorpay webhook ignored: unknown razorpayOrderId={} event={} eventId={}",
                        razorpayOrderId, event, eventId);
                return;
            }

            if (eventId != null && !eventId.isBlank() && eventId.equals(payment.getLastWebhookEventId())) {
                log.info("Duplicate Razorpay webhook ignored: eventId={} orderId={}", eventId, payment.getOrder().getId());
                return;
            }

            switch (event) {
                case "payment.captured" -> {
                    if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.REFUNDED) {
                        log.info("Duplicate payment.captured ignored for already-{} orderId={}",
                                payment.getStatus(), payment.getOrder().getId());
                        return;
                    }
                    long amount = paymentEntity.path("amount").asLong(-1L);
                    String currency = paymentEntity.path("currency").asString("");
                    if (amount != toPaise(payment.getAmountInr()) || !payment.getCurrency().equalsIgnoreCase(currency)) {
                        log.error("Razorpay webhook amount/currency mismatch for orderId={}: got {} {}, expected {} {}",
                                payment.getOrder().getId(), amount, currency,
                                toPaise(payment.getAmountInr()), payment.getCurrency());
                        throw new BadRequestException("Webhook payment amount or currency mismatch");
                    }
                    payment.setRazorpayPaymentId(razorpayPaymentId);
                    payment.setStatus(PaymentStatus.PAID);
                    payment.setEscrowStatus(EscrowStatus.HELD);
                    payment.setLastWebhookEventId(eventId);
                    orderService.markPlaced(payment.getOrder().getId());
                }
                case "payment.failed" -> {
                    if (payment.getStatus() == PaymentStatus.CREATED) {
                        payment.setRazorpayPaymentId(razorpayPaymentId);
                        payment.setStatus(PaymentStatus.FAILED);
                        payment.setLastWebhookEventId(eventId);
                        log.warn("Razorpay payment.failed recorded for orderId={} paymentId={}",
                                payment.getOrder().getId(), razorpayPaymentId);
                    }
                }
                case "refund.processed" -> {
                    if (payment.getStatus() == PaymentStatus.PAID) {
                        payment.setStatus(PaymentStatus.REFUNDED);
                        payment.setEscrowStatus(EscrowStatus.REFUNDED);
                        payment.setLastWebhookEventId(eventId);
                        log.info("Razorpay refund.processed recorded for orderId={}", payment.getOrder().getId());
                    }
                }
                default -> log.info("Ignoring unhandled Razorpay webhook event={} eventId={}", event, eventId);
            }
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to process Razorpay webhook (eventId={}): {}", eventId, e.getMessage(), e);
            throw new BadRequestException("Could not process webhook payload: " + e.getMessage());
        }
    }

    /**
     * MOCKED PAYOUT: marks escrow as RELEASED in the database only.
     * Actual bank/UPI payouts to freelancers (e.g. via RazorpayX) are intentionally mocked.
     */
    @Transactional
    public void releaseEscrow(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment record for order: " + orderId));
        payment.setEscrowStatus(EscrowStatus.RELEASED);
        log.info("MOCKED_FREELANCER_PAYOUT: escrow marked RELEASED for orderId={} (no external payout sent)", orderId);
    }

    private void assertRazorpayKeysConfigured() {
        if (razorpayProperties.getKeyId() == null || razorpayProperties.getKeyId().isBlank()
                || razorpayProperties.getKeySecret() == null || razorpayProperties.getKeySecret().isBlank()) {
            throw new BadRequestException("Razorpay keys are not configured");
        }
    }

    private HttpHeaders razorpayAuthHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(razorpayProperties.getKeyId(), razorpayProperties.getKeySecret());
        return headers;
    }

    private long toPaise(BigDecimal amountInr) {
        return amountInr.multiply(BigDecimal.valueOf(100)).longValueExact();
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private void assertOrderClient(GigOrder order, Long clientId) {
        if (!order.getClient().getId().equals(clientId)) {
            throw new AccessDeniedException("Only the client on this order can perform this payment action");
        }
    }

    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC computation failed", e);
        }
    }
}
