package com.gigindia.app.communication.dto;

import com.gigindia.app.communication.domain.ChatMessage;
import lombok.Getter;

import java.time.Instant;

@Getter
public class ChatMessageResponse {
    private final Long id;
    private final Long orderId;
    private final Long senderId;
    private final String senderName;
    private final String content;
    private final Instant readAt;
    private final Instant createdAt;

    public ChatMessageResponse(ChatMessage message) {
        this.id = message.getId();
        this.orderId = message.getOrder().getId();
        this.senderId = message.getSender().getId();
        this.senderName = message.getSender().getFullName();
        this.content = message.getContent();
        this.readAt = message.getReadAt();
        this.createdAt = message.getCreatedAt();
    }
}
