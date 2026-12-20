package com.gigindia.app.communication.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** Sent by the client over STOMP to /app/orders/{orderId}/chat */
@Getter
@Setter
public class ChatMessageRequest {

    @NotBlank
    private String content;
}
