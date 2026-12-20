package com.gigindia.app.orders.repository;

import com.gigindia.app.orders.domain.RevisionRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RevisionRequestRepository extends JpaRepository<RevisionRequest, Long> {
    List<RevisionRequest> findByOrderIdOrderByCreatedAtDesc(Long orderId);
}
