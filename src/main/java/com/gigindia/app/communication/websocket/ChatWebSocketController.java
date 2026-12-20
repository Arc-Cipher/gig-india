package com.gigindia.app.communication.websocket;

import com.gigindia.app.communication.dto.ChatMessageRequest;
import com.gigindia.app.communication.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * Client sends to: /app/orders/{orderId}/chat
 * Server broadcasts to: /topic/orders/{orderId}/chat  (see ChatService.send)
 *
 * The sender's identity comes from the STOMP session Principal set in
 * JwtChannelInterceptor at CONNECT time — never trust a userId sent in the payload.
 */
@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final ChatService chatService;

    @MessageMapping("/orders/{orderId}/chat")
    public void handleMessage(@DestinationVariable Long orderId,
                               ChatMessageRequest request,
                               Principal principal) {
        String senderEmail = principal.getName(); // == UserDetails.getUsername() == email
        chatService.send(orderId, senderEmail, request.getContent());
    }
}
