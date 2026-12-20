package com.gigindia.app.communication.dto;

import com.gigindia.app.communication.domain.Notification;
import com.gigindia.app.communication.domain.NotificationType;
import lombok.Getter;

import java.time.Instant;

@Getter
public class NotificationResponse {
    private final Long id;
    private final NotificationType type;
    private final String title;
    private final String body;
    private final String link;
    private final boolean read;
    private final Instant createdAt;

    public NotificationResponse(Notification n) {
        this.id = n.getId();
        this.type = n.getType();
        this.title = n.getTitle();
        this.body = n.getBody();
        this.link = n.getLink();
        this.read = n.isRead();
        this.createdAt = n.getCreatedAt();
    }
}
