package com.gigindia.app.identity.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.identity.dto.*;
import com.gigindia.app.identity.service.FreelancerProfileService;
import com.gigindia.app.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class FreelancerProfileController {

    private final FreelancerProfileService profileService;

    @GetMapping("/api/users/me/profile")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<FreelancerProfileResponse> myProfile(@AuthenticationPrincipal CustomUserDetails principal) {
        return ApiResponse.success(profileService.getOrCreate(principal.getId()));
    }

    @PutMapping("/api/users/me/profile")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<FreelancerProfileResponse> updateMyProfile(@AuthenticationPrincipal CustomUserDetails principal,
                                                                  @Valid @RequestBody FreelancerProfileRequest request) {
        return ApiResponse.success("Profile updated", profileService.update(principal.getId(), request));
    }

    /** Public — a client browsing a gig needs to see the seller's profile. */
    @GetMapping("/api/users/{userId}/profile")
    public ApiResponse<FreelancerProfileResponse> publicProfile(@PathVariable Long userId) {
        return ApiResponse.success(profileService.getByUserId(userId));
    }

    @PostMapping("/api/users/me/portfolio")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<PortfolioItemResponse> addPortfolioItem(@AuthenticationPrincipal CustomUserDetails principal,
                                                               @Valid @RequestBody PortfolioItemRequest request) {
        return ApiResponse.success("Portfolio item added", profileService.addPortfolioItem(principal.getId(), request));
    }

    /** Call after uploading via POST /api/files/me?category=PORTFOLIO_IMAGE, with that response's file id. */
    @PatchMapping("/api/users/me/portfolio/{itemId}/image")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<PortfolioItemResponse> setPortfolioImage(@AuthenticationPrincipal CustomUserDetails principal,
                                                                @PathVariable Long itemId,
                                                                @RequestBody Map<String, Long> body) {
        Long fileId = body.get("fileId");
        String imageUrl = "/api/files/" + fileId + "/content";
        return ApiResponse.success(profileService.setPortfolioItemImage(principal.getId(), itemId, imageUrl));
    }

    @GetMapping("/api/users/{userId}/portfolio")
    public ApiResponse<List<PortfolioItemResponse>> portfolio(@PathVariable Long userId) {
        return ApiResponse.success(profileService.getPortfolio(userId));
    }

    @DeleteMapping("/api/users/me/portfolio/{itemId}")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<Void> deletePortfolioItem(@AuthenticationPrincipal CustomUserDetails principal,
                                                 @PathVariable Long itemId) {
        profileService.deletePortfolioItem(principal.getId(), itemId);
        return ApiResponse.success(null);
    }
}
