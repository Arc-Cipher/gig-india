package com.gigindia.app.orders.service;

import com.gigindia.app.common.config.RazorpayProperties;
import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.orders.domain.EscrowStatus;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.OrderStatus;
import com.gigindia.app.orders.domain.Payment;
import com.gigindia.app.orders.domain.PaymentStatus;
import com.gigindia.app.orders.dto.PaymentVerifyRequest;
import com.gigindia.app.orders.dto.RazorpayOrderResponse;
import com.gigindia.app.orders.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceCheckoutTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OrderService orderService;
    @Mock
    private RestTemplate restTemplate;

    private RazorpayProperties props;
    private ObjectMapper objectMapper;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        props = new RazorpayProperties();
        ReflectionTestUtils.setField(props, "keyId", "rzp_test_123");
        ReflectionTestUtils.setField(props, "keySecret", "secret_abc");
        ReflectionTestUtils.setField(props, "webhookSecret", "whsec_xyz");
        objectMapper = new ObjectMapper();
        paymentService = new PaymentService(paymentRepository, props, orderService, restTemplate, objectMapper);
    }

    private GigOrder pendingOrder(long orderId, long clientId, BigDecimal amountInr) {
        User client = new User();
        ReflectionTestUtils.setField(client, "id", clientId);
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", orderId);
        order.setClient(client);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setAmountInr(amountInr);
        return order;
    }

    private String hmac(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    @Test
    void createRazorpayOrderCallsApiAndSavesPayment() {
        GigOrder order = pendingOrder(10L, 1L, BigDecimal.valueOf(1499));
        when(orderService.getEntity(10L)).thenReturn(order);
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.empty());

        JsonNode body = objectMapper.readTree("{\"id\":\"order_rzp_1\",\"amount\":149900,\"currency\":\"INR\"}");
        when(restTemplate.exchange(eq("https://api.razorpay.com/v1/orders"), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(body));

        RazorpayOrderResponse res = paymentService.createRazorpayOrder(10L, 1L);
        assertEquals("order_rzp_1", res.getRazorpayOrderId());
        assertEquals(149900L, res.getAmountInPaise());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void verifyAndCaptureRejectsAmountMismatchEvenWithValidSignature() throws Exception {
        GigOrder order = pendingOrder(10L, 1L, BigDecimal.valueOf(1499));
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setRazorpayOrderId("order_rzp_1");
        payment.setAmountInr(BigDecimal.valueOf(1499));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);

        when(orderService.getEntity(10L)).thenReturn(order);
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));

        JsonNode remote = objectMapper.readTree("{\"id\":\"pay_1\",\"order_id\":\"order_rzp_1\",\"amount\":100,\"currency\":\"INR\",\"status\":\"captured\"}");
        when(restTemplate.exchange(eq("https://api.razorpay.com/v1/payments/pay_1"), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(remote));

        PaymentVerifyRequest req = new PaymentVerifyRequest();
        req.setRazorpayOrderId("order_rzp_1");
        req.setRazorpayPaymentId("pay_1");
        req.setRazorpaySignature(hmac("order_rzp_1|pay_1", "secret_abc"));

        assertThrows(BadRequestException.class, () -> paymentService.verifyAndCapture(10L, 1L, req));
    }

    @Test
    void verifyAndCaptureSucceedsWhenSignatureOrderAndAmountMatch() throws Exception {
        GigOrder order = pendingOrder(10L, 1L, BigDecimal.valueOf(1499));
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setRazorpayOrderId("order_rzp_1");
        payment.setAmountInr(BigDecimal.valueOf(1499));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);

        when(orderService.getEntity(10L)).thenReturn(order);
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));

        JsonNode remote = objectMapper.readTree("{\"id\":\"pay_1\",\"order_id\":\"order_rzp_1\",\"amount\":149900,\"currency\":\"INR\",\"status\":\"captured\"}");
        when(restTemplate.exchange(eq("https://api.razorpay.com/v1/payments/pay_1"), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(remote));

        PaymentVerifyRequest req = new PaymentVerifyRequest();
        req.setRazorpayOrderId("order_rzp_1");
        req.setRazorpayPaymentId("pay_1");
        req.setRazorpaySignature(hmac("order_rzp_1|pay_1", "secret_abc"));

        paymentService.verifyAndCapture(10L, 1L, req);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(EscrowStatus.HELD, payment.getEscrowStatus());
        verify(orderService).markPlaced(10L);
    }
}
