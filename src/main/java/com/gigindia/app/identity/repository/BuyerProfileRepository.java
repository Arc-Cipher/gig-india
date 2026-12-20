package com.gigindia.app.identity.repository;

import com.gigindia.app.identity.domain.BuyerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BuyerProfileRepository extends JpaRepository<BuyerProfile, Long> {
	Optional<BuyerProfile> findByUserId(Long userId);
}
