package com.gigindia.app.orders.service;

import com.gigindia.app.common.config.RazorpayProperties;
import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.orders.domain.EscrowStatus;
import com.gigindia.app.orders.domain.Payment;
import com.gigindia.app.orders.domain.PaymentStatus;
import com.gigindia.app.orders.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentRefundService {

    private static final String RAZORPAY_REFUND_URL_TEMPLATE = "https://api.razorpay.com/v1/payments/%s/refund";

    private final PaymentRepository paymentRepository;
    private final RazorpayProperties razorpayProperties;
    private final RestTemplate restTemplate;

    @Transactional
    public boolean refundIfPaid(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId).orElse(null);
        if (payment == null || payment.getStatus() != PaymentStatus.PAID) {
            return false;
        }

        String rzpPaymentId = payment.getRazorpayPaymentId();
        if (rzpPaymentId != null && (rzpPaymentId.startsWith("local_test_payment_") || rzpPaymentId.startsWith("seed_"))) {
            payment.setStatus(PaymentStatus.REFUNDED);
            payment.setEscrowStatus(EscrowStatus.REFUNDED);
            log.info("Marked local/seed payment as REFUNDED for cancelled orderId={}", orderId);
            return true;
        }

        if (rzpPaymentId == null || rzpPaymentId.isBlank()) {
            throw new BadRequestException("Cannot refund payment without a Razorpay payment id");
        }
        if (razorpayProperties.getKeyId() == null || razorpayProperties.getKeyId().isBlank()
                || razorpayProperties.getKeySecret() == null || razorpayProperties.getKeySecret().isBlank()) {
            throw new BadRequestException("Razorpay keys are not configured for refunds");
        }

        long amountInPaise = payment.getAmountInr().multiply(BigDecimal.valueOf(100)).longValueExact();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBasicAuth(razorpayProperties.getKeyId(), razorpayProperties.getKeySecret());

        String url = String.format(RAZORPAY_REFUND_URL_TEMPLATE, rzpPaymentId);
        JsonNode response;
        try {
            response = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(Map.of("amount", amountInPaise), headers), JsonNode.class
            ).getBody();
        } catch (RestClientException ex) {
            log.error("Razorpay refund API call failed for orderId={} paymentId={}: {}", orderId, rzpPaymentId, ex.getMessage());
            throw new BadRequestException("Razorpay refund failed: " + ex.getMessage());
        }

        if (response == null || !response.hasNonNull("id")) {
            throw new BadRequestException("Razorpay refund returned an invalid response");
        }

        payment.setRazorpayRefundId(response.get("id").asString());
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setEscrowStatus(EscrowStatus.REFUNDED);
        log.info("Razorpay refund succeeded: orderId={} refundId={}", orderId, payment.getRazorpayRefundId());
        return true;
    }
}
