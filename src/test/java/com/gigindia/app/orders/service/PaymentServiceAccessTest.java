package com.gigindia.app.orders.service;

import com.gigindia.app.common.config.RazorpayProperties;
import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.dto.PaymentVerifyRequest;
import com.gigindia.app.orders.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceAccessTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private RazorpayProperties razorpayProperties;
    @Mock
    private OrderService orderService;
    @Mock
    private RestTemplate restTemplate;
    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private PaymentService paymentService;

    private GigOrder orderOwnedBy(long clientId, long freelancerId) {
        User client = new User();
        ReflectionTestUtils.setField(client, "id", clientId);
        User freelancer = new User();
        ReflectionTestUtils.setField(freelancer, "id", freelancerId);
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", 10L);
        order.setClient(client);
        order.setFreelancer(freelancer);
        return order;
    }

    @Test
    void createRazorpayOrderRejectsNonClientUser() {
        when(orderService.getEntity(10L)).thenReturn(orderOwnedBy(1L, 2L));

        assertThrows(AccessDeniedException.class, () -> paymentService.createRazorpayOrder(10L, 99L));
        assertThrows(AccessDeniedException.class, () -> paymentService.createRazorpayOrder(10L, 2L));
        verifyNoInteractions(paymentRepository, restTemplate);
    }

    @Test
    void verifyAndCaptureRejectsNonClientUserBeforeReadingPayment() {
        when(orderService.getEntity(10L)).thenReturn(orderOwnedBy(1L, 2L));

        PaymentVerifyRequest req = new PaymentVerifyRequest();
        req.setRazorpayOrderId("order_123");
        req.setRazorpayPaymentId("pay_123");
        req.setRazorpaySignature("sig");

        assertThrows(AccessDeniedException.class, () -> paymentService.verifyAndCapture(10L, 99L, req));
        assertThrows(AccessDeniedException.class, () -> paymentService.verifyAndCapture(10L, 2L, req));
        verifyNoInteractions(paymentRepository);
    }

    @Test
    void confirmTestPaymentRejectsWhenTestModeIsDisabledByDefault() {
        ReflectionTestUtils.setField(paymentService, "testMode", false);

        assertThrows(BadRequestException.class, () -> paymentService.confirmTestPayment(10L, 1L));
        verifyNoInteractions(orderService, paymentRepository);
    }
}
