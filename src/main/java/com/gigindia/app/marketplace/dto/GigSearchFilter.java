package com.gigindia.app.marketplace.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class GigSearchFilter {
    private String query;        // matches title (contains, case-insensitive)
    private Long categoryId;
    private BigDecimal minPriceInr;
    private BigDecimal maxPriceInr;
    private Integer maxDeliveryDays;
    private BigDecimal minRating;
    private String sortBy = "createdAt"; // createdAt | rating | priceLowToHigh | priceHighToLow
}
