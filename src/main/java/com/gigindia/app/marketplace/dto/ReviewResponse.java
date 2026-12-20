package com.gigindia.app.marketplace.dto;

import com.gigindia.app.marketplace.domain.Review;
import lombok.Getter;

import java.time.Instant;

@Getter
public class ReviewResponse {
    private final Long id;
    private final Long gigId;
    private final Long orderId;
    private final String reviewerName;
    private final int rating;
    private final String comment;
    private final Instant createdAt;

    public ReviewResponse(Review review) {
        this.id = review.getId();
        this.gigId = review.getGig().getId();
        this.orderId = review.getOrder().getId();
        this.reviewerName = review.getReviewer().getFullName();
        this.rating = review.getRating();
        this.comment = review.getComment();
        this.createdAt = review.getCreatedAt();
    }
}
