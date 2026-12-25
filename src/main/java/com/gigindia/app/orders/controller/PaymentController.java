package com.gigindia.app.orders.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.orders.dto.PaymentVerifyRequest;
import com.gigindia.app.orders.dto.RazorpayOrderResponse;
import com.gigindia.app.orders.service.PaymentService;
import com.gigindia.app.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/{orderId}/razorpay-order")
    @PreAuthorize("hasRole('CLIENT')")
    public ApiResponse<RazorpayOrderResponse> createRazorpayOrder(@PathVariable Long orderId,
                                                                   @AuthenticationPrincipal CustomUserDetails principal) {
        return ApiResponse.success(paymentService.createRazorpayOrder(orderId, principal.getId()));
    }

    @PostMapping("/{orderId}/verify")
    @PreAuthorize("hasRole('CLIENT')")
    public ApiResponse<Void> verify(@PathVariable Long orderId,
                                    @AuthenticationPrincipal CustomUserDetails principal,
                                    @Valid @RequestBody PaymentVerifyRequest request) {
        paymentService.verifyAndCapture(orderId, principal.getId(), request);
        return ApiResponse.success("Payment verified", null);
    }

    @PostMapping("/{orderId}/test-confirm")
    @PreAuthorize("hasRole('CLIENT')")
    public ApiResponse<Void> confirmTestPayment(@PathVariable Long orderId,
                                                 @AuthenticationPrincipal CustomUserDetails principal) {
        paymentService.confirmTestPayment(orderId, principal.getId());
        return ApiResponse.success("Local test payment confirmed", null);
    }

    /**
     * Razorpay calls this directly — no user JWT, so it's in SecurityConfig's
     * PUBLIC_ENDPOINTS. Authenticity instead comes from the X-Razorpay-Signature
     * HMAC check inside PaymentService.handleWebhook().
     */
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(HttpServletRequest request,
                                        @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
                                        @RequestHeader(value = "X-Razorpay-Event-Id", required = false) String eventId) throws Exception {
        byte[] rawBytes = request.getInputStream().readAllBytes();
        String rawBody = new String(rawBytes, StandardCharsets.UTF_8);
        paymentService.handleWebhook(rawBody, signature, eventId);
        return ResponseEntity.ok().build();
    }
}
