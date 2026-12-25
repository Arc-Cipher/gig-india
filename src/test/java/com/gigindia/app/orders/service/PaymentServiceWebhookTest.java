package com.gigindia.app.orders.service;

import com.gigindia.app.common.config.RazorpayProperties;
import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.orders.domain.EscrowStatus;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.Payment;
import com.gigindia.app.orders.domain.PaymentStatus;
import com.gigindia.app.orders.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceWebhookTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OrderService orderService;
    @Mock
    private RestTemplate restTemplate;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        RazorpayProperties props = new RazorpayProperties();
        ReflectionTestUtils.setField(props, "keyId", "rzp_test_123");
        ReflectionTestUtils.setField(props, "keySecret", "secret_abc");
        ReflectionTestUtils.setField(props, "webhookSecret", "whsec_xyz");
        paymentService = new PaymentService(paymentRepository, props, orderService, restTemplate, new ObjectMapper());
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
    void rejectsInvalidWebhookSignature() {
        String body = "{\"event\":\"payment.captured\"}";
        assertThrows(BadRequestException.class,
                () -> paymentService.handleWebhook(body, "bad_sig", "evt_1"));
    }

    @Test
    void handlesCapturedWebhookAndIgnoresDuplicateEvent() throws Exception {
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", 10L);
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setRazorpayOrderId("order_rzp_1");
        payment.setAmountInr(BigDecimal.valueOf(1499));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);

        when(paymentRepository.findByRazorpayOrderId("order_rzp_1")).thenReturn(Optional.of(payment));

        String payload = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_1",
                        "order_id": "order_rzp_1",
                        "amount": 149900,
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;
        String sig = hmac(payload, "whsec_xyz");

        paymentService.handleWebhook(payload, sig, "evt_1");
        paymentService.handleWebhook(payload, sig, "evt_1");

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(EscrowStatus.HELD, payment.getEscrowStatus());
        verify(orderService, times(1)).markPlaced(10L);
    }

    @Test
    void marksPaymentFailedOnPaymentFailedEvent() throws Exception {
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", 10L);
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setRazorpayOrderId("order_rzp_2");
        payment.setAmountInr(BigDecimal.valueOf(500));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);

        when(paymentRepository.findByRazorpayOrderId("order_rzp_2")).thenReturn(Optional.of(payment));

        String payload = "{\"event\":\"payment.failed\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_fail\",\"order_id\":\"order_rzp_2\"}}}}";
        paymentService.handleWebhook(payload, hmac(payload, "whsec_xyz"), "evt_2");

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }
}
