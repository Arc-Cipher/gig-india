package com.gigindia.app.identity.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.repository.FileAssetRepository;
import com.gigindia.app.identity.domain.FreelancerProfile;
import com.gigindia.app.identity.domain.PortfolioItem;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.dto.*;
import com.gigindia.app.identity.repository.FreelancerProfileRepository;
import com.gigindia.app.identity.repository.PortfolioItemRepository;
import com.gigindia.app.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FreelancerProfileService {

    // Same cap as file uploads (PORTFOLIO_IMAGE/DOC in FileAssetService) — keeps the
    // "how many portfolio pieces can I add" story consistent across files and links.
    private static final int MAX_PORTFOLIO_ITEMS = 6;

    private final FreelancerProfileRepository profileRepository;
    private final PortfolioItemRepository portfolioItemRepository;
    private final UserRepository userRepository;
    private final FileAssetRepository fileAssetRepository;

    /** Profiles are created lazily — first GET or PUT for a freelancer creates an empty one. */
    @Transactional
    public FreelancerProfileResponse getOrCreate(Long userId) {
        FreelancerProfile profile = profileRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
            FreelancerProfile newProfile = new FreelancerProfile();
            newProfile.setUser(user);
            return profileRepository.save(newProfile);
        });
        return new FreelancerProfileResponse(profile);
    }

    @Transactional
    public FreelancerProfileResponse update(Long userId, FreelancerProfileRequest request) {
        FreelancerProfile profile = getEntityOrCreate(userId);

        if (request.getHeadline() != null) profile.setHeadline(request.getHeadline());
        if (request.getBio() != null) profile.setBio(request.getBio());
        if (request.getCity() != null) profile.setCity(request.getCity());
        if (request.getState() != null) profile.setState(request.getState());
        if (request.getSkills() != null) profile.setSkills(request.getSkills());
        if (request.getLanguages() != null) profile.setLanguages(request.getLanguages());

        return new FreelancerProfileResponse(profile);
    }

    public FreelancerProfileResponse getByUserId(Long userId) {
        FreelancerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No profile for user: " + userId));
        return new FreelancerProfileResponse(profile);
    }

    @Transactional
    public PortfolioItemResponse addPortfolioItem(Long userId, PortfolioItemRequest request) {
        FreelancerProfile profile = getEntityOrCreate(userId);

        if (portfolioItemRepository.countByProfileId(profile.getId()) >= MAX_PORTFOLIO_ITEMS) {
            throw new BadRequestException("Limit reached: at most " + MAX_PORTFOLIO_ITEMS + " portfolio items allowed");
        }

        PortfolioItem item = new PortfolioItem();
        item.setProfile(profile);
        item.setTitle(request.getTitle());
        item.setDescription(request.getDescription());
        item.setProjectUrl(request.getProjectUrl());
        // imageUrl is set separately, after uploading via POST /api/files/me?category=PORTFOLIO_IMAGE —
        // see updatePortfolioItemImage(). Kept as two steps so the image-upload limit (FileAssetService)
        // and the portfolio-item limit (this class) don't have to agree on one combined request shape.
        portfolioItemRepository.save(item);
        return new PortfolioItemResponse(item);
    }

    @Transactional
    public PortfolioItemResponse setPortfolioItemImage(Long userId, Long itemId, Long fileId) {
        if (fileId == null) {
            throw new BadRequestException("fileId is required");
        }
        PortfolioItem item = getOwnedItem(userId, itemId);
        FileAsset asset = fileAssetRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found: " + fileId));
        if (asset.getCategory() != FileCategory.PORTFOLIO_IMAGE) {
            throw new BadRequestException("Only PORTFOLIO_IMAGE files can be attached to portfolio items");
        }
        if (asset.getOwnerUser() == null || !asset.getOwnerUser().getId().equals(userId)) {
            throw new AccessDeniedException("This file does not belong to you");
        }
        String url = (asset.getUrl() != null && !asset.getUrl().isBlank())
                ? asset.getUrl()
                : "/api/files/" + asset.getId() + "/content";
        item.setImageUrl(url);
        return new PortfolioItemResponse(item);
    }

    public List<PortfolioItemResponse> getPortfolio(Long userId) {
        FreelancerProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No profile for user: " + userId));
        return portfolioItemRepository.findByProfileIdOrderByCreatedAtDesc(profile.getId()).stream()
                .map(PortfolioItemResponse::new).collect(Collectors.toList());
    }

    @Transactional
    public void deletePortfolioItem(Long userId, Long itemId) {
        PortfolioItem item = getOwnedItem(userId, itemId);
        portfolioItemRepository.delete(item);
    }

    private PortfolioItem getOwnedItem(Long userId, Long itemId) {
        PortfolioItem item = portfolioItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio item not found: " + itemId));
        if (!item.getProfile().getUser().getId().equals(userId)) {
            throw new UnauthorizedException("This portfolio item does not belong to you");
        }
        return item;
    }

    private FreelancerProfile getEntityOrCreate(Long userId) {
        return profileRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
            FreelancerProfile newProfile = new FreelancerProfile();
            newProfile.setUser(user);
            return profileRepository.save(newProfile);
        });
    }
}
