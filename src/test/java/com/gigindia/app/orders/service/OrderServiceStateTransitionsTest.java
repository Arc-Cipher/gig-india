package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.identity.domain.FreelancerProfile;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.FreelancerProfileRepository;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.domain.GigPackage;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceStateTransitionsTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private DeliveryRepository deliveryRepository;
    @Mock
    private com.gigindia.app.marketplace.repository.GigPackageRepository gigPackageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FreelancerProfileRepository freelancerProfileRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private PaymentRefundService paymentRefundService;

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
                notificationService,
                paymentRefundService
        );
    }

    private GigOrder order(OrderStatus status, int revisions) {
        User client = new User();
        ReflectionTestUtils.setField(client, "id", 1L);
        client.setFullName("Client");
        User freelancer = new User();
        ReflectionTestUtils.setField(freelancer, "id", 2L);
        freelancer.setFullName("Freelancer");
        Gig gig = new Gig();
        ReflectionTestUtils.setField(gig, "id", 5L);
        gig.setTitle("API Build");
        GigPackage pkg = new GigPackage();
        ReflectionTestUtils.setField(pkg, "id", 9L);
        pkg.setTitle("Standard");

        GigOrder o = new GigOrder();
        ReflectionTestUtils.setField(o, "id", 50L);
        o.setClient(client);
        o.setFreelancer(freelancer);
        o.setGig(gig);
        o.setGigPackage(pkg);
        o.setStatus(status);
        o.setRevisionsRemaining(revisions);
        o.setAmountInr(BigDecimal.valueOf(2500));
        return o;
    }

    @Test
    void startProgressRequiresFreelancerAndPlacedStatus() {
        when(orderRepository.findById(50L)).thenReturn(Optional.of(order(OrderStatus.PLACED, 1)));
        assertThrows(UnauthorizedException.class, () -> orderService.startProgress(50L, 1L));

        OrderResponse started = orderService.startProgress(50L, 2L);
        assertEquals(OrderStatus.IN_PROGRESS, started.getStatus());
    }

    @Test
    void requestRevisionDecrementsCounterAndBlocksWhenExhausted() {
        when(orderRepository.findById(50L)).thenReturn(Optional.of(order(OrderStatus.DELIVERED, 1)));
        OrderResponse rev = orderService.requestRevision(50L, 1L, "Fix alignment");
        assertEquals(OrderStatus.REVISION, rev.getStatus());
        assertEquals(0, rev.getRevisionsRemaining());

        when(orderRepository.findById(50L)).thenReturn(Optional.of(order(OrderStatus.DELIVERED, 0)));
        assertThrows(BadRequestException.class, () -> orderService.requestRevision(50L, 1L, "Another change"));
    }

    @Test
    void completeReleasesEscrowAndIncrementsCompletedOrders() {
        GigOrder delivered = order(OrderStatus.DELIVERED, 1);
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PAID);
        payment.setEscrowStatus(EscrowStatus.HELD);
        FreelancerProfile profile = new FreelancerProfile();
        profile.setCompletedOrders(4);

        when(orderRepository.findById(50L)).thenReturn(Optional.of(delivered));
        when(paymentRepository.findByOrderId(50L)).thenReturn(Optional.of(payment));
        when(freelancerProfileRepository.findByUserId(2L)).thenReturn(Optional.of(profile));

        OrderResponse completed = orderService.complete(50L, 1L);
        assertEquals(OrderStatus.COMPLETED, completed.getStatus());
        assertNotNull(completed.getCompletedAt());
        assertEquals(EscrowStatus.RELEASED, payment.getEscrowStatus());
        assertEquals(5, profile.getCompletedOrders());
    }
}
