package com.gigindia.app.marketplace.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.ConflictException;
import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.identity.domain.FreelancerProfile;
import com.gigindia.app.identity.repository.FreelancerProfileRepository;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.domain.Review;
import com.gigindia.app.marketplace.dto.ReviewRequest;
import com.gigindia.app.marketplace.dto.ReviewResponse;
import com.gigindia.app.marketplace.repository.GigRepository;
import com.gigindia.app.marketplace.repository.ReviewRepository;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.OrderStatus;
import com.gigindia.app.orders.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final FreelancerProfileRepository freelancerProfileRepository;
    private final GigRepository gigRepository;

    @Transactional
    public ReviewResponse create(Long reviewerId, ReviewRequest request) {
        GigOrder order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.getOrderId()));

        if (!order.getClient().getId().equals(reviewerId)) {
            throw new UnauthorizedException("Only the client on this order can leave a review");
        }
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BadRequestException("Can only review a completed order");
        }
        if (reviewRepository.existsByOrderId(order.getId())) {
            throw new ConflictException("This order has already been reviewed");
        }

        Review review = new Review();
        review.setOrder(order);
        review.setGig(order.getGig());
        review.setReviewer(order.getClient());
        review.setRating(request.getRating());
        review.setComment(request.getComment());
        reviewRepository.save(review);

        recalculateGigRating(order.getGig());

        return new ReviewResponse(review);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getForGig(Long gigId, Pageable pageable) {
        return reviewRepository.findByGigIdOrderByCreatedAtDesc(gigId, pageable)
                .map(ReviewResponse::new);
    }

    private void recalculateGigRating(Gig gig) {
        List<Review> reviews = reviewRepository.findByGigIdOrderByCreatedAtDesc(gig.getId());
        double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
        gig.setAvgRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        gig.setReviewCount(reviews.size());

        List<Long> sellerGigIds = gigRepository.findBySellerId(gig.getSeller().getId()).stream()
            .map(Gig::getId)
            .toList();
        List<Review> sellerReviews = sellerGigIds.stream()
            .flatMap(gigId -> reviewRepository.findByGigIdOrderByCreatedAtDesc(gigId).stream())
            .toList();
        double sellerAvg = sellerReviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
        freelancerProfileRepository.findByUserId(gig.getSeller().getId()).ifPresent((FreelancerProfile profile) ->
            profile.setAvgRating(BigDecimal.valueOf(sellerAvg).setScale(2, RoundingMode.HALF_UP)));
    }
}
