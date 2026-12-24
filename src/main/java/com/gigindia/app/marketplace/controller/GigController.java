package com.gigindia.app.marketplace.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.marketplace.domain.GigStatus;
import com.gigindia.app.marketplace.dto.GigCreateRequest;
import com.gigindia.app.marketplace.dto.GigResponse;
import com.gigindia.app.marketplace.dto.GigSearchFilter;
import com.gigindia.app.marketplace.dto.GigSummaryResponse;
import com.gigindia.app.marketplace.service.GigSearchService;
import com.gigindia.app.marketplace.service.GigService;
import com.gigindia.app.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/gigs")
@RequiredArgsConstructor
public class GigController {

    private final GigService gigService;
    private final GigSearchService gigSearchService;

    @GetMapping("/search")
    public ApiResponse<Page<GigSummaryResponse>> search(GigSearchFilter filter, Pageable pageable) {
        return ApiResponse.success(gigSearchService.search(filter, pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<GigResponse> getById(@PathVariable Long id) {
        return ApiResponse.success(gigService.getById(id));
    }

    @GetMapping("/seller/{sellerId}")
    public ApiResponse<List<GigResponse>> bySeller(@AuthenticationPrincipal CustomUserDetails principal,
                                                   @PathVariable Long sellerId) {
        Long requesterId = principal != null ? principal.getId() : null;
        return ApiResponse.success(gigService.getBySeller(sellerId, requesterId));
    }

    @PostMapping
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<ApiResponse<GigResponse>> create(@AuthenticationPrincipal CustomUserDetails principal,
                                                           @Valid @RequestBody GigCreateRequest request) {
        GigResponse response = gigService.create(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Gig created", response));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<GigResponse> update(@AuthenticationPrincipal CustomUserDetails principal,
                                           @PathVariable Long id,
                                           @Valid @RequestBody GigCreateRequest request) {
        return ApiResponse.success("Gig updated", gigService.update(id, principal.getId(), request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<GigResponse> updateStatus(@AuthenticationPrincipal CustomUserDetails principal,
                                                 @PathVariable Long id,
                                                 @RequestParam GigStatus status) {
        return ApiResponse.success(gigService.updateStatus(id, principal.getId(), status));
    }
}
