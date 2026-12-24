package com.gigindia.app.marketplace.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.domain.*;
import com.gigindia.app.marketplace.dto.GigCreateRequest;
import com.gigindia.app.marketplace.dto.GigPackageRequest;
import com.gigindia.app.marketplace.dto.GigResponse;
import com.gigindia.app.marketplace.repository.GigRepository;
import com.gigindia.app.orders.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GigService {

    private final GigRepository gigRepository;
    private final UserRepository userRepository;
    private final CategoryService categoryService;
    private final OrderRepository orderRepository;

    @Transactional
    public GigResponse create(Long sellerId, GigCreateRequest request) {
        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + sellerId));

        Category category = categoryService.getEntityById(request.getCategoryId());

        Gig gig = new Gig();
        gig.setSeller(seller);
        gig.setCategory(category);
        gig.setTitle(request.getTitle());
        gig.setDescription(request.getDescription());
        gig.setThumbnailUrl(request.getThumbnailUrl());
        if (request.getTags() != null) gig.setTags(request.getTags());
        gig.setStatus(GigStatus.DRAFT);

        for (GigPackageRequest pr : request.getPackages()) {
            GigPackage pkg = new GigPackage();
            pkg.setGig(gig);
            pkg.setTier(pr.getTier());
            pkg.setTitle(pr.getTitle());
            pkg.setDescription(pr.getDescription());
            pkg.setPriceInr(pr.getPriceInr());
            pkg.setDeliveryDays(pr.getDeliveryDays());
            pkg.setRevisions(pr.getRevisions());
            gig.getPackages().add(pkg);
        }

        gigRepository.save(gig);
        return new GigResponse(gig);
    }

    @Transactional(readOnly = true)
    public GigResponse getById(Long id) {
        return new GigResponse(getEntityById(id));
    }

    public Gig getEntityById(Long id) {
        return gigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Gig not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<GigResponse> getBySeller(Long sellerId, Long requesterId) {
        boolean isOwner = requesterId != null && requesterId.equals(sellerId);
        return gigRepository.findBySellerId(sellerId).stream()
                .filter(gig -> isOwner || gig.getStatus() == GigStatus.ACTIVE)
                .map(GigResponse::new).collect(Collectors.toList());
    }

    @Transactional
    public GigResponse updateStatus(Long gigId, Long requesterId, GigStatus newStatus) {
        Gig gig = getEntityById(gigId);
        assertOwner(gig, requesterId);

        if (newStatus == GigStatus.ACTIVE && gig.getPackages().isEmpty()) {
            throw new BadRequestException("Cannot activate a gig with no packages");
        }
        gig.setStatus(newStatus);
        return new GigResponse(gig);
    }

    @Transactional
    public GigResponse update(Long gigId, Long requesterId, GigCreateRequest request) {
        Gig gig = getEntityById(gigId);
        assertOwner(gig, requesterId);

        Set<PackageTier> seenTiers = new HashSet<>();
        for (GigPackageRequest pr : request.getPackages()) {
            if (!seenTiers.add(pr.getTier())) {
                throw new BadRequestException("Duplicate package tier: " + pr.getTier());
            }
        }

        Category category = categoryService.getEntityById(request.getCategoryId());
        gig.setTitle(request.getTitle());
        gig.setDescription(request.getDescription());
        gig.setCategory(category);
        if (request.getThumbnailUrl() != null) {
            gig.setThumbnailUrl(request.getThumbnailUrl());
        }
        gig.getTags().clear();
        if (request.getTags() != null) {
            gig.getTags().addAll(request.getTags());
        }

        Map<PackageTier, GigPackage> existingByTier = new HashMap<>();
        for (GigPackage existing : gig.getPackages()) {
            existingByTier.put(existing.getTier(), existing);
        }

        for (GigPackageRequest pr : request.getPackages()) {
            GigPackage pkg = existingByTier.get(pr.getTier());
            if (pkg == null) {
                pkg = new GigPackage();
                pkg.setGig(gig);
                pkg.setTier(pr.getTier());
                gig.getPackages().add(pkg);
            }
            pkg.setTitle(pr.getTitle());
            pkg.setDescription(pr.getDescription());
            pkg.setPriceInr(pr.getPriceInr());
            pkg.setDeliveryDays(pr.getDeliveryDays());
            pkg.setRevisions(pr.getRevisions());
        }

        gig.getPackages().removeIf(pkg -> {
            if (seenTiers.contains(pkg.getTier())) {
                return false;
            }
            if (pkg.getId() != null && orderRepository.existsByGigPackageId(pkg.getId())) {
                throw new BadRequestException("Cannot remove " + pkg.getTier() + " package because orders already exist for it");
            }
            return true;
        });

        return new GigResponse(gig);
    }

    private void assertOwner(Gig gig, Long requesterId) {
        if (!gig.getSeller().getId().equals(requesterId)) {
            throw new UnauthorizedException("You do not own this gig");
        }
    }
}
