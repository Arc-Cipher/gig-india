package com.gigindia.app.marketplace.repository;

import com.gigindia.app.marketplace.domain.Gig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface GigRepository extends JpaRepository<Gig, Long>, JpaSpecificationExecutor<Gig> {
    List<Gig> findBySellerId(Long sellerId);
}
