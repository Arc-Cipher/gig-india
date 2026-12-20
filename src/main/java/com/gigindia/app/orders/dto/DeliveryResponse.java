package com.gigindia.app.orders.dto;

import com.gigindia.app.orders.domain.Delivery;
import lombok.Getter;

import java.time.Instant;

@Getter
public class DeliveryResponse {
    private final Long id;
    private final Long orderId;
    private final String message;
    private final String fileUrl;
    private final Instant createdAt;

    public DeliveryResponse(Delivery delivery) {
        this.id = delivery.getId();
        this.orderId = delivery.getOrder().getId();
        this.message = delivery.getMessage();
        this.fileUrl = delivery.getFileUrl();
        this.createdAt = delivery.getCreatedAt();
    }
}
