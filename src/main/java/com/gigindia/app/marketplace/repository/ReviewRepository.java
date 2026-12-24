package com.gigindia.app.marketplace.repository;

import com.gigindia.app.marketplace.domain.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByGigIdOrderByCreatedAtDesc(Long gigId);
    Page<Review> findByGigIdOrderByCreatedAtDesc(Long gigId, Pageable pageable);
    Optional<Review> findByOrderId(Long orderId);
    boolean existsByOrderId(Long orderId);
}
