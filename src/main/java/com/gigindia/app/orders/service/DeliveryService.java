package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.domain.NotificationType;
import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.repository.FileAssetRepository;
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

import java.net.URI;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeliveryService {

    private static final Pattern INTERNAL_FILE_URL = Pattern.compile("^/api/files/(\\d+)/content$");
    private static final int MAX_FILE_URL_LENGTH = 2048;

    private final DeliveryRepository deliveryRepository;
    private final RevisionRequestRepository revisionRequestRepository;
    private final OrderService orderService;
    private final NotificationService notificationService;
    private final FileAssetRepository fileAssetRepository;

    @Transactional
    public DeliveryResponse deliver(Long orderId, Long freelancerId, DeliveryRequest request) {
        GigOrder order = orderService.getEntity(orderId);
        if (!order.getFreelancer().getId().equals(freelancerId)) {
            throw new UnauthorizedException("Only the freelancer on this order can deliver it");
        }

        String validatedFileUrl = validateAndNormalizeFileUrl(orderId, request.getFileUrl());

        Delivery delivery = new Delivery();
        delivery.setOrder(order);
        delivery.setMessage(request.getMessage());
        delivery.setFileUrl(validatedFileUrl);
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

    private String validateAndNormalizeFileUrl(Long orderId, String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String trimmed = rawUrl.trim();
        if (trimmed.length() > MAX_FILE_URL_LENGTH) {
            throw new BadRequestException("Delivery fileUrl is too long");
        }

        Matcher internalMatcher = INTERNAL_FILE_URL.matcher(trimmed);
        if (internalMatcher.matches()) {
            long fileId = Long.parseLong(internalMatcher.group(1));
            FileAsset asset = fileAssetRepository.findById(fileId)
                    .orElseThrow(() -> new BadRequestException("Referenced delivery file does not exist"));
            if (asset.getCategory() != FileCategory.DELIVERY_FILE
                    || asset.getOrder() == null
                    || !asset.getOrder().getId().equals(orderId)) {
                throw new BadRequestException("Delivery file does not belong to this order");
            }
            return trimmed;
        }

        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid delivery fileUrl");
        }

        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getHost().isBlank()) {
            throw new BadRequestException("Delivery fileUrl must be an uploaded delivery file or a valid https:// URL");
        }
        return trimmed;
    }
}
