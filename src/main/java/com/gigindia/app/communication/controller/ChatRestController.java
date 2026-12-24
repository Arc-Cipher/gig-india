package com.gigindia.app.communication.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.communication.dto.ChatMessageResponse;
import com.gigindia.app.communication.service.ChatService;
import com.gigindia.app.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST is only used to load chat *history* when a user opens an order.
 * New messages while the chat is open go over the WebSocket (see ChatWebSocketController).
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatRestController {

    private final ChatService chatService;

    @GetMapping("/orders/{orderId}/messages")
    public ApiResponse<Page<ChatMessageResponse>> history(@AuthenticationPrincipal CustomUserDetails principal,
                                                            @PathVariable Long orderId,
                                                            @PageableDefault(size = 50) Pageable pageable) {
        return ApiResponse.success(chatService.history(orderId, principal.getId(), pageable));
    }
}
