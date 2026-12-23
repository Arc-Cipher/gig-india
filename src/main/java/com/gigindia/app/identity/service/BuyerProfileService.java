package com.gigindia.app.identity.service;

import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.identity.domain.BuyerProfile;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.dto.BuyerProfileRequest;
import com.gigindia.app.identity.dto.BuyerProfileResponse;
import com.gigindia.app.identity.repository.BuyerProfileRepository;
import com.gigindia.app.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BuyerProfileService {

	private final BuyerProfileRepository buyerProfileRepository;
	private final UserRepository userRepository;

	@Transactional
	public BuyerProfileResponse getOrCreate(Long userId) {
		return new BuyerProfileResponse(getOrCreateEntity(userId));
	}

	@Transactional
	public BuyerProfileResponse update(Long userId, BuyerProfileRequest request) {
		BuyerProfile profile = getOrCreateEntity(userId);
		if (request.getCompanyName() != null) profile.setCompanyName(request.getCompanyName());
		if (request.getIndustry() != null) profile.setIndustry(request.getIndustry());
		if (request.getWebsite() != null) profile.setWebsite(request.getWebsite());
		if (request.getDescription() != null) profile.setDescription(request.getDescription());
		if (request.getCity() != null) profile.setCity(request.getCity());
		if (request.getState() != null) profile.setState(request.getState());
		if (request.getCountry() != null) profile.setCountry(request.getCountry());
		if (request.getGstNumber() != null) profile.setGstNumber(request.getGstNumber());
		return new BuyerProfileResponse(buyerProfileRepository.save(profile));
	}

	@Transactional(readOnly = true)
	public BuyerProfileResponse getByUserId(Long userId, Long requesterId) {
		boolean isSelf = requesterId != null && requesterId.equals(userId);
		return buyerProfileRepository.findByUserId(userId)
				.map(profile -> isSelf ? new BuyerProfileResponse(profile) : BuyerProfileResponse.publicView(profile))
				.orElseGet(() -> {
					User user = userRepository.findById(userId)
							.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
					BuyerProfile emptyProfile = new BuyerProfile();
					emptyProfile.setUser(user);
					return isSelf ? new BuyerProfileResponse(emptyProfile) : BuyerProfileResponse.publicView(emptyProfile);
				});
	}

	private BuyerProfile getOrCreateEntity(Long userId) {
		return buyerProfileRepository.findByUserId(userId).orElseGet(() -> {
			User user = userRepository.findById(userId)
					.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
			BuyerProfile profile = new BuyerProfile();
			profile.setUser(user);
			return buyerProfileRepository.save(profile);
		});
	}
}
