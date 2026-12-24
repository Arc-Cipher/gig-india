package com.gigindia.app.orders.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.orders.dto.*;
import com.gigindia.app.orders.service.DeliveryService;
import com.gigindia.app.orders.service.OrderService;
import com.gigindia.app.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final DeliveryService deliveryService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ApiResponse<OrderResponse>> create(@AuthenticationPrincipal CustomUserDetails principal,
                                                              @Valid @RequestBody OrderCreateRequest request) {
        OrderResponse response = orderService.create(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Order created — proceed to payment", response));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> getById(@AuthenticationPrincipal CustomUserDetails principal,
                                               @PathVariable Long id) {
        return ApiResponse.success(orderService.getById(id, principal.getId()));
    }

    @GetMapping("/my/client")
    @PreAuthorize("hasRole('CLIENT')")
    public ApiResponse<Page<OrderResponse>> myOrdersAsClient(@AuthenticationPrincipal CustomUserDetails principal,
                                                             @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.success(orderService.getForClient(principal.getId(), pageable));
    }

    @GetMapping("/my/freelancer")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<Page<OrderResponse>> myOrdersAsFreelancer(@AuthenticationPrincipal CustomUserDetails principal,
                                                                 @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.success(orderService.getForFreelancer(principal.getId(), pageable));
    }

    @PatchMapping("/{id}/start")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<OrderResponse> start(@AuthenticationPrincipal CustomUserDetails principal,
                                             @PathVariable Long id) {
        return ApiResponse.success(orderService.startProgress(id, principal.getId()));
    }

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasRole('FREELANCER')")
    public ApiResponse<DeliveryResponse> deliver(@AuthenticationPrincipal CustomUserDetails principal,
                                                  @PathVariable Long id,
                                                  @Valid @RequestBody DeliveryRequest request) {
        return ApiResponse.success("Delivered", deliveryService.deliver(id, principal.getId(), request));
    }

    @GetMapping("/{id}/deliveries")
    public ApiResponse<List<DeliveryResponse>> deliveries(@AuthenticationPrincipal CustomUserDetails principal,
                                                          @PathVariable Long id) {
        return ApiResponse.success(deliveryService.getForOrder(id, principal.getId()));
    }

    @PostMapping("/{id}/request-revision")
    @PreAuthorize("hasRole('CLIENT')")
    public ApiResponse<OrderResponse> requestRevision(@AuthenticationPrincipal CustomUserDetails principal,
                                                       @PathVariable Long id,
                                                       @Valid @RequestBody RevisionRequestDto dto) {
        OrderResponse response = orderService.requestRevision(id, principal.getId(), dto.getMessage());
        deliveryService.logRevisionRequest(id, dto);
        return ApiResponse.success("Revision requested", response);
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('CLIENT')")
    public ApiResponse<OrderResponse> complete(@AuthenticationPrincipal CustomUserDetails principal,
                                                @PathVariable Long id) {
        return ApiResponse.success("Order completed", orderService.complete(id, principal.getId()));
    }

    @PatchMapping("/{id}/cancel")
    public ApiResponse<OrderResponse> cancel(@AuthenticationPrincipal CustomUserDetails principal,
                                              @PathVariable Long id) {
        return ApiResponse.success("Order cancelled", orderService.cancel(id, principal.getId()));
    }
}
