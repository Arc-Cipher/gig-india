package com.gigindia.app.marketplace.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.marketplace.dto.ReviewRequest;
import com.gigindia.app.marketplace.dto.ReviewResponse;
import com.gigindia.app.marketplace.service.ReviewService;
import com.gigindia.app.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ApiResponse<ReviewResponse> create(@AuthenticationPrincipal CustomUserDetails principal,
                                              @Valid @RequestBody ReviewRequest request) {
        return ApiResponse.success("Review submitted", reviewService.create(principal.getId(), request));
    }

    @GetMapping("/gig/{gigId}")
    public ApiResponse<List<ReviewResponse>> forGig(@PathVariable Long gigId) {
        return ApiResponse.success(reviewService.getForGig(gigId));
    }
}
