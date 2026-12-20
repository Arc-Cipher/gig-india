package com.gigindia.app.communication.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.communication.dto.NotificationResponse;
import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ApiResponse<List<NotificationResponse>> mine(@AuthenticationPrincipal CustomUserDetails principal) {
        return ApiResponse.success(notificationService.getForUser(principal.getId()));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount(@AuthenticationPrincipal CustomUserDetails principal) {
        return ApiResponse.success(Map.of("count", notificationService.unreadCount(principal.getId())));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<Void> markRead(@AuthenticationPrincipal CustomUserDetails principal,
                                       @PathVariable Long id) {
        notificationService.markRead(id, principal.getId());
        return ApiResponse.success(null);
    }

    @PatchMapping("/read-all")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal CustomUserDetails principal) {
        notificationService.markAllRead(principal.getId());
        return ApiResponse.success(null);
    }
}
