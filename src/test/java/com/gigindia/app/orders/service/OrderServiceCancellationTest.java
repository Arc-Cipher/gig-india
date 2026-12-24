package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.FreelancerProfileRepository;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.repository.GigPackageRepository;
import com.gigindia.app.orders.domain.EscrowStatus;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.OrderStatus;
import com.gigindia.app.orders.domain.Payment;
import com.gigindia.app.orders.domain.PaymentStatus;
import com.gigindia.app.orders.dto.OrderResponse;
import com.gigindia.app.orders.repository.DeliveryRepository;
import com.gigindia.app.orders.repository.OrderRepository;
import com.gigindia.app.orders.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceCancellationTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private DeliveryRepository deliveryRepository;
    @Mock
    private GigPackageRepository gigPackageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FreelancerProfileRepository freelancerProfileRepository;
    @Mock
    private NotificationService notificationService;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository,
                paymentRepository,
                deliveryRepository,
                gigPackageRepository,
                userRepository,
                freelancerProfileRepository,
                new OrderStateMachine(),
                notificationService
        );
    }

    private GigOrder sampleOrder(OrderStatus status) {
        User client = new User();
        ReflectionTestUtils.setField(client, "id", 1L);
        client.setFullName("Client");
        User freelancer = new User();
        ReflectionTestUtils.setField(freelancer, "id", 2L);
        freelancer.setFullName("Freelancer");
        Gig gig = new Gig();
        ReflectionTestUtils.setField(gig, "id", 5L);
        gig.setTitle("Logo Design");
        com.gigindia.app.marketplace.domain.GigPackage pkg = new com.gigindia.app.marketplace.domain.GigPackage();
        ReflectionTestUtils.setField(pkg, "id", 9L);
        pkg.setTitle("Basic");

        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", 100L);
        order.setClient(client);
        order.setFreelancer(freelancer);
        order.setGig(gig);
        order.setGigPackage(pkg);
        order.setStatus(status);
        order.setAmountInr(BigDecimal.valueOf(1000));
        return order;
    }

    @Test
    void clientCanCancelBeforeDeliveryAndPaidOrderIsRefunded() {
        GigOrder order = sampleOrder(OrderStatus.IN_PROGRESS);
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        payment.setEscrowStatus(EscrowStatus.HELD);

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(deliveryRepository.existsByOrderId(100L)).thenReturn(false);
        when(paymentRepository.findByOrderId(100L)).thenReturn(Optional.of(payment));

        OrderResponse res = orderService.cancel(100L, 1L);
        assertEquals(OrderStatus.CANCELLED, res.getStatus());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(EscrowStatus.REFUNDED, payment.getEscrowStatus());
    }

    @Test
    void clientCannotCancelAfterDelivery() {
        GigOrder delivered = sampleOrder(OrderStatus.DELIVERED);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(delivered));
        assertThrows(BadRequestException.class, () -> orderService.cancel(100L, 1L));

        GigOrder inProgressWithDelivery = sampleOrder(OrderStatus.IN_PROGRESS);
        when(orderRepository.findById(100L)).thenReturn(Optional.of(inProgressWithDelivery));
        when(deliveryRepository.existsByOrderId(100L)).thenReturn(true);
        assertThrows(BadRequestException.class, () -> orderService.cancel(100L, 1L));
    }

    @Test
    void freelancerCanCancelDeliveredOrderAndRefundsClient() {
        GigOrder delivered = sampleOrder(OrderStatus.DELIVERED);
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        payment.setEscrowStatus(EscrowStatus.HELD);

        when(orderRepository.findById(100L)).thenReturn(Optional.of(delivered));
        when(paymentRepository.findByOrderId(100L)).thenReturn(Optional.of(payment));

        OrderResponse res = orderService.cancel(100L, 2L);
        assertEquals(OrderStatus.CANCELLED, res.getStatus());
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }

    @Test
    void outsiderCannotCancelOrder() {
        when(orderRepository.findById(100L)).thenReturn(Optional.of(sampleOrder(OrderStatus.PLACED)));
        assertThrows(UnauthorizedException.class, () -> orderService.cancel(100L, 99L));
    }
}
