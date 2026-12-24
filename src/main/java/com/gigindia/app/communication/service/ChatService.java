package com.gigindia.app.communication.service;

import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.domain.ChatMessage;
import com.gigindia.app.communication.dto.ChatMessageResponse;
import com.gigindia.app.communication.repository.ChatMessageRepository;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public ChatMessageResponse send(Long orderId, String senderEmail, String content) {
        GigOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        User sender = userRepository.findByEmail(senderEmail)
                .orElseThrow(() -> new com.gigindia.app.common.exception.ResourceNotFoundException("User not found: " + senderEmail));

        assertParticipant(order, sender.getId());

        ChatMessage message = new ChatMessage();
        message.setOrder(order);
        message.setSender(sender);
        message.setContent(content);
        chatMessageRepository.save(message);

        ChatMessageResponse response = new ChatMessageResponse(message);

        // Broadcast to everyone subscribed to this order's chat thread.
        messagingTemplate.convertAndSend("/topic/orders/" + orderId + "/chat", response);

        // Push a notification to the *other* participant (not the sender).
        User recipient = order.getClient().getId().equals(sender.getId()) ? order.getFreelancer() : order.getClient();
        notificationService.notifyUser(recipient, com.gigindia.app.communication.domain.NotificationType.MESSAGE,
                "New message from " + sender.getFullName(),
                content.length() > 100 ? content.substring(0, 100) + "…" : content,
                "/orders/" + orderId);

        return response;
    }

    @Transactional(readOnly = true)
    public Page<ChatMessageResponse> history(Long orderId, Long requesterId, Pageable pageable) {
        GigOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        assertParticipant(order, requesterId);

        return chatMessageRepository.findByOrderIdOrderByCreatedAtDesc(orderId, pageable)
                .map(ChatMessageResponse::new);
    }

    private void assertParticipant(GigOrder order, Long userId) {
        if (!order.getClient().getId().equals(userId) && !order.getFreelancer().getId().equals(userId)) {
            throw new UnauthorizedException("You are not part of this order's chat");
        }
    }
}
