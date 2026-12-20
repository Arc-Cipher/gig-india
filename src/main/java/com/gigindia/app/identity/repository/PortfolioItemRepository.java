package com.gigindia.app.identity.repository;

import com.gigindia.app.identity.domain.PortfolioItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PortfolioItemRepository extends JpaRepository<PortfolioItem, Long> {
    List<PortfolioItem> findByProfileIdOrderByCreatedAtDesc(Long profileId);
    long countByProfileId(Long profileId);
}
