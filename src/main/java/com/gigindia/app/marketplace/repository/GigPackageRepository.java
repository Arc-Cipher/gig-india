package com.gigindia.app.marketplace.repository;

import com.gigindia.app.marketplace.domain.GigPackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GigPackageRepository extends JpaRepository<GigPackage, Long> {
    List<GigPackage> findByGigId(Long gigId);
}
