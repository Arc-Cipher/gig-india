package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.domain.NotificationType;
import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.orders.domain.Delivery;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.RevisionRequest;
import com.gigindia.app.orders.dto.DeliveryRequest;
import com.gigindia.app.orders.dto.DeliveryResponse;
import com.gigindia.app.orders.dto.RevisionRequestDto;
import com.gigindia.app.orders.repository.DeliveryRepository;
import com.gigindia.app.orders.repository.RevisionRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final RevisionRequestRepository revisionRequestRepository;
    private final OrderService orderService;
    private final NotificationService notificationService;

    @Transactional
    public DeliveryResponse deliver(Long orderId, Long freelancerId, DeliveryRequest request) {
        GigOrder order = orderService.getEntity(orderId);
        if (!order.getFreelancer().getId().equals(freelancerId)) {
            throw new UnauthorizedException("Only the freelancer on this order can deliver it");
        }

        Delivery delivery = new Delivery();
        delivery.setOrder(order);
        delivery.setMessage(request.getMessage());
        delivery.setFileUrl(request.getFileUrl());
        deliveryRepository.save(delivery);

        orderService.markDelivered(order); // validates IN_PROGRESS/REVISION -> DELIVERED

        notificationService.notifyUser(order.getClient(), NotificationType.ORDER,
                "Delivery received", "\"" + order.getGig().getTitle() + "\" has been delivered — review it",
                "/orders/" + orderId);
        return new DeliveryResponse(delivery);
    }

    @Transactional(readOnly = true)
    public List<DeliveryResponse> getForOrder(Long orderId, Long requesterId) {
        GigOrder order = orderService.getEntity(orderId);
        if (!order.getClient().getId().equals(requesterId) && !order.getFreelancer().getId().equals(requesterId)) {
            throw new AccessDeniedException("Only the client or freelancer on this order can view deliveries");
        }
        return deliveryRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(DeliveryResponse::new).collect(Collectors.toList());
    }

    @Transactional
    public void logRevisionRequest(Long orderId, RevisionRequestDto dto) {
        // OrderService.requestRevision() already validated the transition and decremented
        // the counter; this just persists the message for the freelancer to read.
        GigOrder order = orderService.getEntity(orderId);
        RevisionRequest rr = new RevisionRequest();
        rr.setOrder(order);
        rr.setMessage(dto.getMessage());
        revisionRequestRepository.save(rr);
    }
}
