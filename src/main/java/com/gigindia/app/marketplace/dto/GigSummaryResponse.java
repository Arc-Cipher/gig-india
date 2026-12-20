package com.gigindia.app.marketplace.dto;

import com.gigindia.app.marketplace.domain.Gig;
import lombok.Getter;

import java.math.BigDecimal;

/** Lighter DTO for search/listing pages — avoids serializing every package. */
@Getter
public class GigSummaryResponse {
    private final Long id;
    private final String title;
    private final String thumbnailUrl;
    private final String sellerName;
    private final String categoryName;
    private final BigDecimal avgRating;
    private final int reviewCount;
    private final BigDecimal startingPriceInr;

    public GigSummaryResponse(Gig gig) {
        this.id = gig.getId();
        this.title = gig.getTitle();
        this.thumbnailUrl = gig.getThumbnailUrl();
        this.sellerName = gig.getSeller().getFullName();
        this.categoryName = gig.getCategory().getName();
        this.avgRating = gig.getAvgRating();
        this.reviewCount = gig.getReviewCount();
        this.startingPriceInr = gig.getPackages().stream()
                .map(p -> p.getPriceInr())
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    }
}
