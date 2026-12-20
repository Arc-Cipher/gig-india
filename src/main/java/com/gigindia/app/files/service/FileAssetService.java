package com.gigindia.app.files.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.dto.FileAssetResponse;
import com.gigindia.app.files.repository.FileAssetRepository;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.repository.GigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FileAssetService {

    // How many files a user/gig may hold per category.
    // AVATAR is 1 by nature (a new upload replaces the old one, not a limit check).
    private static final Map<FileCategory, Integer> MAX_PER_CATEGORY = Map.of(
            FileCategory.PORTFOLIO_IMAGE, 6,
            FileCategory.PORTFOLIO_DOC, 6,
            FileCategory.GIG_IMAGE, 6
    );

    // Prototype-level guardrail so nobody accidentally fills the DB with huge blobs.
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private final FileAssetRepository fileAssetRepository;
    private final UserRepository userRepository;
    private final GigRepository gigRepository;

    @Transactional
    public FileAssetResponse uploadUserFile(Long userId, FileCategory category, MultipartFile file) {
        if (category == FileCategory.GIG_IMAGE) {
            throw new BadRequestException("Use the gig upload endpoint for GIG_IMAGE");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        validateFile(file);

        if (category == FileCategory.AVATAR) {
            // Replace, don't accumulate.
            fileAssetRepository.findFirstByOwnerUserIdAndCategory(userId, category)
                    .ifPresent(fileAssetRepository::delete);
        } else {
            enforceLimit(fileAssetRepository.countByOwnerUserIdAndCategory(userId, category), category);
        }

        FileAsset asset = buildAsset(file, category);
        asset.setOwnerUser(user);
        fileAssetRepository.save(asset);
        return new FileAssetResponse(asset);
    }

    @Transactional
    public FileAssetResponse uploadGigImage(Long gigId, Long requesterId, MultipartFile file) {
        Gig gig = gigRepository.findById(gigId)
                .orElseThrow(() -> new ResourceNotFoundException("Gig not found: " + gigId));

        if (!gig.getSeller().getId().equals(requesterId)) {
            throw new UnauthorizedException("You do not own this gig");
        }

        validateFile(file);
        enforceLimit(fileAssetRepository.countByGigIdAndCategory(gigId, FileCategory.GIG_IMAGE), FileCategory.GIG_IMAGE);

        FileAsset asset = buildAsset(file, FileCategory.GIG_IMAGE);
        asset.setGig(gig);
        FileAsset savedAsset = fileAssetRepository.save(asset);
        gig.setThumbnailUrl("/api/files/" + savedAsset.getId() + "/content");
        return new FileAssetResponse(savedAsset);
    }

    @Transactional(readOnly = true)
    public FileAsset getRawById(Long id) {
        return fileAssetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("File not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<FileAssetResponse> getForUser(Long userId, FileCategory category) {
        return fileAssetRepository.findByOwnerUserIdAndCategoryOrderByCreatedAtAsc(userId, category).stream()
                .map(FileAssetResponse::new).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FileAssetResponse> getForGig(Long gigId) {
        return fileAssetRepository.findByGigIdAndCategoryOrderByCreatedAtAsc(gigId, FileCategory.GIG_IMAGE).stream()
                .map(FileAssetResponse::new).collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long fileId, Long requesterId) {
        FileAsset asset = getRawById(fileId);

        boolean isOwner = asset.getOwnerUser() != null && asset.getOwnerUser().getId().equals(requesterId);
        boolean isGigOwner = asset.getGig() != null && asset.getGig().getSeller().getId().equals(requesterId);

        if (!isOwner && !isGigOwner) {
            throw new UnauthorizedException("You do not own this file");
        }
        fileAssetRepository.delete(asset);
    }

    private void enforceLimit(long currentCount, FileCategory category) {
        int max = MAX_PER_CATEGORY.get(category);
        if (currentCount >= max) {
            throw new BadRequestException(
                    "Limit reached: at most " + max + " " + category.name().toLowerCase().replace('_', ' ') + " files allowed");
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("No file provided");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("File too large — max 5 MB");
        }
    }

    private FileAsset buildAsset(MultipartFile file, FileCategory category) {
        FileAsset asset = new FileAsset();
        asset.setCategory(category);
        asset.setFileName(file.getOriginalFilename());
        asset.setContentType(file.getContentType());
        asset.setSizeBytes(file.getSize());
        try {
            asset.setData(file.getBytes());
        } catch (IOException e) {
            throw new BadRequestException("Could not read uploaded file");
        }
        return asset;
    }
}
