package com.gigindia.app.identity.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.identity.dto.UserResponse;
import com.gigindia.app.identity.service.UserService;
import com.gigindia.app.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal CustomUserDetails principal) {
        return ApiResponse.success(userService.getCurrent(principal.getId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> getById(@AuthenticationPrincipal CustomUserDetails principal,
                                             @PathVariable Long id) {
        Long requesterId = principal != null ? principal.getId() : null;
        return ApiResponse.success(userService.getById(id, requesterId));
    }
}
