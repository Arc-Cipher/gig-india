package com.gigindia.app.identity.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.identity.dto.BuyerProfileRequest;
import com.gigindia.app.identity.dto.BuyerProfileResponse;
import com.gigindia.app.identity.service.BuyerProfileService;
import com.gigindia.app.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/buyer/profile")
@RequiredArgsConstructor
public class BuyerProfileController {

	private final BuyerProfileService buyerProfileService;

	@GetMapping
	@PreAuthorize("hasRole('CLIENT')")
	public ApiResponse<BuyerProfileResponse> myProfile(@AuthenticationPrincipal CustomUserDetails principal) {
		return ApiResponse.success(buyerProfileService.getOrCreate(principal.getId()));
	}

	@PutMapping
	@PreAuthorize("hasRole('CLIENT')")
	public ApiResponse<BuyerProfileResponse> updateMyProfile(@AuthenticationPrincipal CustomUserDetails principal,
															  @Valid @RequestBody BuyerProfileRequest request) {
		return ApiResponse.success("Buyer profile updated", buyerProfileService.update(principal.getId(), request));
	}

	@GetMapping("/{userId}")
	public ApiResponse<BuyerProfileResponse> publicProfile(@AuthenticationPrincipal CustomUserDetails principal,
															@PathVariable Long userId) {
		Long requesterId = principal != null ? principal.getId() : null;
		return ApiResponse.success(buyerProfileService.getByUserId(userId, requesterId));
	}
}
