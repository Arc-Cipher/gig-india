package com.gigindia.app.orders.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Everything the React checkout screen needs to open Razorpay Checkout. */
@Getter
@AllArgsConstructor
public class RazorpayOrderResponse {
    private Long internalOrderId;
    private String razorpayOrderId;
    private long amountInPaise;
    private String currency;
    private String razorpayKeyId; // public key, safe to expose to frontend
}
