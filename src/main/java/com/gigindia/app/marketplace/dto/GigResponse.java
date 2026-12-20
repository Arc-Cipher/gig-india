package com.gigindia.app.marketplace.dto;

import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.domain.GigStatus;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
public class GigResponse {
    private final Long id;
    private final Long sellerId;
    private final String sellerName;
    private final Long categoryId;
    private final String categoryName;
    private final String title;
    private final String description;
    private final String thumbnailUrl;
    private final GigStatus status;
    private final Set<String> tags;
    private final BigDecimal avgRating;
    private final int reviewCount;
    private final List<GigPackageResponse> packages;

    public GigResponse(Gig gig) {
        this.id = gig.getId();
        this.sellerId = gig.getSeller().getId();
        this.sellerName = gig.getSeller().getFullName();
        this.categoryId = gig.getCategory().getId();
        this.categoryName = gig.getCategory().getName();
        this.title = gig.getTitle();
        this.description = gig.getDescription();
        this.thumbnailUrl = gig.getThumbnailUrl();
        this.status = gig.getStatus();
        this.tags = gig.getTags() != null ? new HashSet<>(gig.getTags()) : Collections.emptySet();
        this.avgRating = gig.getAvgRating();
        this.reviewCount = gig.getReviewCount();
        this.packages = gig.getPackages() != null
                ? gig.getPackages().stream().map(GigPackageResponse::new).collect(Collectors.toList())
                : Collections.emptyList();
    }
}
