package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.domain.NotificationType;
import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.identity.domain.FreelancerProfile;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.FreelancerProfileRepository;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.domain.GigPackage;
import com.gigindia.app.marketplace.repository.GigPackageRepository;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.OrderStatus;
import com.gigindia.app.orders.dto.OrderCreateRequest;
import com.gigindia.app.orders.dto.OrderResponse;
import com.gigindia.app.orders.repository.DeliveryRepository;
import com.gigindia.app.orders.repository.OrderRepository;
import com.gigindia.app.orders.repository.PaymentRepository;
import com.gigindia.app.orders.domain.PaymentStatus;
import com.gigindia.app.orders.domain.EscrowStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final DeliveryRepository deliveryRepository;
    private final GigPackageRepository gigPackageRepository;
    private final UserRepository userRepository;
    private final FreelancerProfileRepository freelancerProfileRepository;
    private final OrderStateMachine stateMachine;
    private final NotificationService notificationService;

    @Transactional
    public OrderResponse create(Long clientId, OrderCreateRequest request) {
        GigPackage pkg = gigPackageRepository.findById(request.getGigPackageId())
                .orElseThrow(() -> new ResourceNotFoundException("Package not found: " + request.getGigPackageId()));

        User client = userRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + clientId));
        User freelancer = pkg.getGig().getSeller();

        if (freelancer.getId().equals(clientId)) {
            throw new BadRequestException("You cannot order your own gig");
        }

        GigOrder order = new GigOrder();
        order.setGig(pkg.getGig());
        order.setGigPackage(pkg);
        order.setClient(client);
        order.setFreelancer(freelancer);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setAmountInr(pkg.getPriceInr()); // price snapshot — protects against later price edits
        order.setRequirements(request.getRequirements());
        order.setRevisionsRemaining(pkg.getRevisions());
        order.setDeliveryDueAt(Instant.now().plus(pkg.getDeliveryDays(), ChronoUnit.DAYS));

        orderRepository.save(order);
        return new OrderResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long orderId, Long requesterId) {
        return new OrderResponse(getEntityAuthorized(orderId, requesterId));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getForClient(Long clientId, Pageable pageable) {
        return orderRepository.findByClientIdOrderByCreatedAtDesc(clientId, pageable)
                .map(OrderResponse::new);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> getForFreelancer(Long freelancerId, Pageable pageable) {
        return orderRepository.findByFreelancerIdOrderByCreatedAtDesc(freelancerId, pageable)
                .map(OrderResponse::new);
    }

    /** Called by PaymentService once Razorpay signature verification succeeds. */
    @Transactional
    public void markPlaced(Long orderId) {
        GigOrder order = getEntity(orderId);
        stateMachine.assertTransitionAllowed(order.getStatus(), OrderStatus.PLACED);
        order.setStatus(OrderStatus.PLACED);

        notificationService.notifyUser(order.getFreelancer(), NotificationType.ORDER,
                "New order received", "\"" + order.getGig().getTitle() + "\" — payment confirmed",
                "/orders/" + order.getId());
        notificationService.notifyUser(order.getClient(), NotificationType.PAYMENT,
                "Payment confirmed", "Your order for \"" + order.getGig().getTitle() + "\" is placed",
                "/orders/" + order.getId());
    }

    @Transactional
    public OrderResponse startProgress(Long orderId, Long freelancerId) {
        GigOrder order = getEntity(orderId);
        assertFreelancer(order, freelancerId);
        stateMachine.assertTransitionAllowed(order.getStatus(), OrderStatus.IN_PROGRESS);
        order.setStatus(OrderStatus.IN_PROGRESS);

        notificationService.notifyUser(order.getClient(), NotificationType.ORDER,
                "Work has started", order.getFreelancer().getFullName() + " started work on your order",
                "/orders/" + order.getId());
        return new OrderResponse(order);
    }

    /** Status flip only — DeliveryService.deliver() creates the Delivery record and calls this. */
    @Transactional
    void markDelivered(GigOrder order) {
        stateMachine.assertTransitionAllowed(order.getStatus(), OrderStatus.DELIVERED);
        order.setStatus(OrderStatus.DELIVERED);
    }

    @Transactional
    public OrderResponse requestRevision(Long orderId, Long clientId, String message) {
        GigOrder order = getEntity(orderId);
        assertClient(order, clientId);
        stateMachine.assertTransitionAllowed(order.getStatus(), OrderStatus.REVISION);

        if (order.getRevisionsRemaining() <= 0) {
            throw new BadRequestException("No revisions remaining on this order");
        }
        order.setRevisionsRemaining(order.getRevisionsRemaining() - 1);
        order.setStatus(OrderStatus.REVISION);
        // NOTE: the RevisionRequest row itself (with `message`) is created by the caller
        // via RevisionRequestRepository — kept out of this service to avoid a circular
        // dependency between order status logic and the revision-history table.

        notificationService.notifyUser(order.getFreelancer(), NotificationType.ORDER,
                "Revision requested", message, "/orders/" + order.getId());
        return new OrderResponse(order);
    }

    @Transactional
    public OrderResponse complete(Long orderId, Long clientId) {
        GigOrder order = getEntity(orderId);
        assertClient(order, clientId);
        stateMachine.assertTransitionAllowed(order.getStatus(), OrderStatus.COMPLETED);

        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(Instant.now());

        paymentRepository.findByOrderId(orderId)
            .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
            .ifPresent(payment -> payment.setEscrowStatus(EscrowStatus.RELEASED));

        FreelancerProfile profile = freelancerProfileRepository.findByUserId(order.getFreelancer().getId())
                .orElse(null);
        if (profile != null) {
            profile.setCompletedOrders(profile.getCompletedOrders() + 1);
        }
        // Escrow release to the freelancer's payout is mocked for the prototype —
        // see PaymentService.releaseEscrow(). Flagging: real payouts (RazorpayX) are phase 2.

        notificationService.notifyUser(order.getFreelancer(), NotificationType.ORDER,
                "Order completed", "\"" + order.getGig().getTitle() + "\" was marked complete by the client",
                "/orders/" + order.getId());
        return new OrderResponse(order);
    }

    @Transactional
    public OrderResponse cancel(Long orderId, Long requesterId) {
        GigOrder order = getEntity(orderId);
        boolean isClient = order.getClient().getId().equals(requesterId);
        boolean isFreelancer = order.getFreelancer().getId().equals(requesterId);
        if (!isClient && !isFreelancer) {
            throw new UnauthorizedException("You are not part of this order");
        }

        if (isClient && (order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.REVISION
                || deliveryRepository.existsByOrderId(orderId))) {
            throw new BadRequestException("Clients cannot cancel an order after a delivery has been submitted");
        }

        stateMachine.assertTransitionAllowed(order.getStatus(), OrderStatus.CANCELLED);
        order.setStatus(OrderStatus.CANCELLED);

        boolean refunded = paymentRepository.findByOrderId(orderId)
                .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
                .map(payment -> {
                    payment.setStatus(PaymentStatus.REFUNDED);
                    payment.setEscrowStatus(EscrowStatus.REFUNDED);
                    return true;
                })
                .orElse(false);

        User otherParty = isClient ? order.getFreelancer() : order.getClient();
        String note = refunded
                ? "\"" + order.getGig().getTitle() + "\" was cancelled and payment was refunded"
                : "\"" + order.getGig().getTitle() + "\" was cancelled";
        notificationService.notifyUser(otherParty, NotificationType.ORDER,
                "Order cancelled", note, "/orders/" + order.getId());
        return new OrderResponse(order);
    }

    GigOrder getEntity(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
    }

    private GigOrder getEntityAuthorized(Long orderId, Long requesterId) {
        GigOrder order = getEntity(orderId);
        if (!order.getClient().getId().equals(requesterId) && !order.getFreelancer().getId().equals(requesterId)) {
            throw new UnauthorizedException("You are not part of this order");
        }
        return order;
    }

    private void assertClient(GigOrder order, Long userId) {
        if (!order.getClient().getId().equals(userId)) {
            throw new UnauthorizedException("Only the client on this order can do that");
        }
    }

    private void assertFreelancer(GigOrder order, Long userId) {
        if (!order.getFreelancer().getId().equals(userId)) {
            throw new UnauthorizedException("Only the freelancer on this order can do that");
        }
    }
}
