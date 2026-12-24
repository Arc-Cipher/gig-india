package com.gigindia.app.communication.service;

import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.domain.Notification;
import com.gigindia.app.communication.domain.NotificationType;
import com.gigindia.app.communication.dto.NotificationResponse;
import com.gigindia.app.communication.repository.NotificationRepository;
import com.gigindia.app.identity.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Central place to create + push a notification. Call notifyUser(...) from any
 * other service (order placed, delivery received, etc). Nothing outside this
 * module currently calls it yet — wiring those calls into OrderService /
 * PaymentService / DeliveryService is the next step, kept separate to avoid
 * adding new dependencies into already-built services without discussing it first.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public void notifyUser(User user, NotificationType type, String title, String body, String link) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setLink(link);
        notificationRepository.save(notification);

        // Pushed only to this user's private queue — requires them to be connected
        // over the same JWT-authenticated STOMP session (see JwtChannelInterceptor).
        messagingTemplate.convertAndSendToUser(
                user.getEmail(), "/queue/notifications", new NotificationResponse(notification));
    }

    public Page<NotificationResponse> getForUser(Long userId, Pageable pageable) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(NotificationResponse::new);
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long notificationId, Long requesterId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        if (!notification.getUser().getId().equals(requesterId)) {
            throw new UnauthorizedException("This notification does not belong to you");
        }
        notification.setRead(true);
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .forEach(n -> n.setRead(true));
    }
}
