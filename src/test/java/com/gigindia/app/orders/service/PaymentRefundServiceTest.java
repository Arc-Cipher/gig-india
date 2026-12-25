package com.gigindia.app.orders.service;

import com.gigindia.app.common.config.RazorpayProperties;
import com.gigindia.app.orders.domain.EscrowStatus;
import com.gigindia.app.orders.domain.Payment;
import com.gigindia.app.orders.domain.PaymentStatus;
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

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentRefundServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private RestTemplate restTemplate;

    private PaymentRefundService refundService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        RazorpayProperties props = new RazorpayProperties();
        ReflectionTestUtils.setField(props, "keyId", "rzp_test_123");
        ReflectionTestUtils.setField(props, "keySecret", "secret_abc");
        refundService = new PaymentRefundService(paymentRepository, props, restTemplate);
        objectMapper = new ObjectMapper();
    }

    @Test
    void returnsFalseWhenOrderIsUnpaid() {
        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.empty());
        assertFalse(refundService.refundIfPaid(10L));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void refundsLocalTestPaymentWithoutCallingRazorpay() {
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        payment.setEscrowStatus(EscrowStatus.HELD);
        payment.setRazorpayPaymentId("local_test_payment_123");
        payment.setAmountInr(BigDecimal.valueOf(500));

        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));

        assertTrue(refundService.refundIfPaid(10L));
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(EscrowStatus.REFUNDED, payment.getEscrowStatus());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void callsRazorpayRefundApiForRealPaidOrder() {
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        payment.setEscrowStatus(EscrowStatus.HELD);
        payment.setRazorpayPaymentId("pay_real_123");
        payment.setAmountInr(BigDecimal.valueOf(1499));

        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(payment));
        JsonNode body = objectMapper.readTree("{\"id\":\"rfnd_123\",\"status\":\"processed\"}");
        when(restTemplate.exchange(
                eq("https://api.razorpay.com/v1/payments/pay_real_123/refund"),
                eq(HttpMethod.POST),
                any(HttpEntity.class),
                eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(body));

        assertTrue(refundService.refundIfPaid(10L));
        assertEquals("rfnd_123", payment.getRazorpayRefundId());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(EscrowStatus.REFUNDED, payment.getEscrowStatus());
    }
}
