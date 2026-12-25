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
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FileAssetService {

    // How many files a user/gig may hold per category.
    // AVATAR is 1 by nature (a new upload replaces the old one, not a limit check).
    private static final Map<FileCategory, Integer> MAX_PER_CATEGORY = Map.of(
            FileCategory.PORTFOLIO_IMAGE, 6,
            FileCategory.PORTFOLIO_DOC, 6,
            FileCategory.GIG_IMAGE, 6,
            FileCategory.DELIVERY_FILE, 10
    );

    // Prototype-level guardrail so nobody accidentally fills the DB with huge blobs.
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Set<String> DOC_TYPES = Set.of("application/pdf");
    private static final Set<String> DELIVERY_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf", "application/zip", "text/plain"
    );

    private static final Map<String, Set<String>> ALLOWED_EXTENSIONS = Map.of(
            "image/jpeg", Set.of("jpg", "jpeg"),
            "image/png", Set.of("png"),
            "image/webp", Set.of("webp"),
            "application/pdf", Set.of("pdf"),
            "application/zip", Set.of("zip"),
            "text/plain", Set.of("txt")
    );

    private final FileAssetRepository fileAssetRepository;
    private final UserRepository userRepository;
    private final GigRepository gigRepository;
    private final OrderRepository orderRepository;
    private final CloudinaryStorageService cloudinaryStorageService;

    @Transactional
    public FileAssetResponse uploadUserFile(Long userId, FileCategory category, MultipartFile file) {
        if (category == FileCategory.GIG_IMAGE) {
            throw new BadRequestException("Use the gig upload endpoint for GIG_IMAGE");
        }
        if (category == FileCategory.DELIVERY_FILE) {
            throw new BadRequestException("Use the order upload endpoint for DELIVERY_FILE");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        ValidatedFile validated = validateFile(file, category);

        if (category == FileCategory.AVATAR) {
            // Replace, don't accumulate.
            fileAssetRepository.findFirstByOwnerUserIdAndCategory(userId, category)
                    .ifPresent(existing -> {
                        cloudinaryStorageService.delete(existing.getCloudinaryPublicId(), existing.getCloudinaryResourceType());
                        fileAssetRepository.delete(existing);
                    });
        } else {
            enforceLimit(fileAssetRepository.countByOwnerUserIdAndCategory(userId, category), category);
        }

        FileAsset asset = buildAsset(validated, category);
        asset.setOwnerUser(user);
        fileAssetRepository.save(asset);
        return new FileAssetResponse(asset);
    }

    @Transactional
    public FileAssetResponse uploadGigImage(Long gigId, Long requesterId, MultipartFile file) {
        Gig gig = gigRepository.findById(gigId)
                .orElseThrow(() -> new ResourceNotFoundException("Gig not found: " + gigId));

        if (!gig.getSeller().getId().equals(requesterId)) {
            throw new AccessDeniedException("You do not own this gig");
        }

        ValidatedFile validated = validateFile(file, FileCategory.GIG_IMAGE);
        enforceLimit(fileAssetRepository.countByGigIdAndCategory(gigId, FileCategory.GIG_IMAGE), FileCategory.GIG_IMAGE);

        FileAsset asset = buildAsset(validated, FileCategory.GIG_IMAGE);
        asset.setGig(gig);
        FileAsset savedAsset = fileAssetRepository.save(asset);
        gig.setThumbnailUrl(savedAsset.getUrl());
        return new FileAssetResponse(savedAsset);
    }

    @Transactional
    public FileAssetResponse uploadDeliveryFile(Long orderId, Long requesterId, MultipartFile file) {
        GigOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (!order.getFreelancer().getId().equals(requesterId)) {
            throw new AccessDeniedException("Only the freelancer on this order can upload delivery files");
        }

        ValidatedFile validated = validateFile(file, FileCategory.DELIVERY_FILE);
        enforceLimit(fileAssetRepository.countByOrderIdAndCategory(orderId, FileCategory.DELIVERY_FILE),
                FileCategory.DELIVERY_FILE);

        FileAsset asset = buildAsset(validated, FileCategory.DELIVERY_FILE);
        asset.setOrder(order);
        asset.setOwnerUser(order.getFreelancer());
        FileAsset savedAsset = fileAssetRepository.save(asset);
        return new FileAssetResponse(savedAsset);
    }

    @Transactional(readOnly = true)
    public FileAsset getRawById(Long id) {
        return fileAssetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("File not found: " + id));
    }

    @Transactional(readOnly = true)
    public FileAsset getAuthorizedById(Long id, Long requesterId) {
        FileAsset asset = getRawById(id);
        if (isPublicCategory(asset.getCategory())) {
            return asset;
        }
        if (requesterId == null) {
            throw new UnauthorizedException("Authentication required to access this file");
        }
        if (asset.getCategory() == FileCategory.PORTFOLIO_DOC) {
            if (asset.getOwnerUser() == null || !asset.getOwnerUser().getId().equals(requesterId)) {
                throw new AccessDeniedException("You do not have permission to access this file");
            }
            return asset;
        }
        if (asset.getCategory() == FileCategory.DELIVERY_FILE) {
            GigOrder order = asset.getOrder();
            if (order == null || (!order.getClient().getId().equals(requesterId)
                    && !order.getFreelancer().getId().equals(requesterId))) {
                throw new AccessDeniedException("You do not have permission to access this delivery file");
            }
            return asset;
        }
        throw new AccessDeniedException("You do not have permission to access this file");
    }

    @Transactional(readOnly = true)
    public List<FileAssetResponse> getForUser(Long userId, FileCategory category, Long requesterId) {
        if (category == FileCategory.GIG_IMAGE) {
            throw new BadRequestException("Use the gig files endpoint for GIG_IMAGE");
        }
        if (category == FileCategory.DELIVERY_FILE) {
            throw new BadRequestException("Use the order files endpoint for DELIVERY_FILE");
        }
        if (!isPublicCategory(category)) {
            if (requesterId == null) {
                throw new UnauthorizedException("Authentication required to list private files");
            }
            if (!userId.equals(requesterId)) {
                throw new AccessDeniedException("You do not have permission to list these files");
            }
        }
        return fileAssetRepository.findByOwnerUserIdAndCategoryOrderByCreatedAtAsc(userId, category).stream()
                .map(FileAssetResponse::new).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FileAssetResponse> getForGig(Long gigId) {
        return fileAssetRepository.findByGigIdAndCategoryOrderByCreatedAtAsc(gigId, FileCategory.GIG_IMAGE).stream()
                .map(FileAssetResponse::new).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FileAssetResponse> getForOrder(Long orderId, Long requesterId) {
        if (requesterId == null) {
            throw new UnauthorizedException("Authentication required to list delivery files");
        }
        GigOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (!order.getClient().getId().equals(requesterId) && !order.getFreelancer().getId().equals(requesterId)) {
            throw new AccessDeniedException("You do not have permission to list delivery files for this order");
        }
        return fileAssetRepository.findByOrderIdAndCategoryOrderByCreatedAtAsc(orderId, FileCategory.DELIVERY_FILE).stream()
                .map(FileAssetResponse::new).collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long fileId, Long requesterId) {
        FileAsset asset = getRawById(fileId);

        boolean isOwner = asset.getOwnerUser() != null && asset.getOwnerUser().getId().equals(requesterId);
        boolean isGigOwner = asset.getGig() != null && asset.getGig().getSeller().getId().equals(requesterId);
        boolean isDeliveryFreelancer = asset.getCategory() == FileCategory.DELIVERY_FILE
                && asset.getOrder() != null && asset.getOrder().getFreelancer().getId().equals(requesterId);

        if (asset.getCategory() == FileCategory.DELIVERY_FILE) {
            if (!isDeliveryFreelancer) {
                throw new AccessDeniedException("You do not own this file");
            }
        } else if (!isOwner && !isGigOwner) {
            throw new AccessDeniedException("You do not own this file");
        }
        cloudinaryStorageService.delete(asset.getCloudinaryPublicId(), asset.getCloudinaryResourceType());
        fileAssetRepository.delete(asset);
    }

    @Transactional(readOnly = true)
    public String resolveAccessUrl(Long fileId, Long requesterId) {
        FileAsset asset = getAuthorizedById(fileId, requesterId);
        if (isPublicCategory(asset.getCategory()) && asset.getUrl() != null && !asset.getUrl().isBlank()) {
            return asset.getUrl();
        }
        return cloudinaryStorageService.generateSignedDownloadUrl(
                asset.getCloudinaryPublicId(), asset.getCloudinaryResourceType()).url();
    }

    public boolean isPublicCategory(FileCategory category) {
        return category == FileCategory.AVATAR
                || category == FileCategory.PORTFOLIO_IMAGE
                || category == FileCategory.GIG_IMAGE;
    }

    private void enforceLimit(long currentCount, FileCategory category) {
        int max = MAX_PER_CATEGORY.get(category);
        if (currentCount >= max) {
            throw new BadRequestException(
                    "Limit reached: at most " + max + " " + category.name().toLowerCase().replace('_', ' ') + " files allowed");
        }
    }

    private ValidatedFile validateFile(MultipartFile file, FileCategory category) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("No file provided");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("File too large — max 5 MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Could not read uploaded file");
        }

        if (bytes.length == 0 || bytes.length > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Invalid file size");
        }

        String sanitizedName = sanitizeFileName(file.getOriginalFilename());
        String ext = extractExtension(sanitizedName);
        String detectedMime = detectMimeType(bytes);

        if (detectedMime == null) {
            throw new BadRequestException("Unsupported or unrecognized file content");
        }
        if (!isMimeAllowedForCategory(category, detectedMime)) {
            throw new BadRequestException("File type " + detectedMime + " is not allowed for " + category.name());
        }

        Set<String> allowedExts = ALLOWED_EXTENSIONS.getOrDefault(detectedMime, Set.of());
        if (ext.isEmpty() || !allowedExts.contains(ext)) {
            throw new BadRequestException("File extension does not match detected file content (" + detectedMime + ")");
        }

        String claimedMime = file.getContentType();
        if (claimedMime != null && !claimedMime.isBlank()
                && !"application/octet-stream".equalsIgnoreCase(claimedMime)
                && !claimedMime.equalsIgnoreCase(detectedMime)) {
            throw new BadRequestException("Declared Content-Type does not match actual file content");
        }

        return new ValidatedFile(sanitizedName, detectedMime, bytes);
    }

    private boolean isMimeAllowedForCategory(FileCategory category, String mimeType) {
        return switch (category) {
            case AVATAR, PORTFOLIO_IMAGE, GIG_IMAGE -> IMAGE_TYPES.contains(mimeType);
            case PORTFOLIO_DOC -> DOC_TYPES.contains(mimeType);
            case DELIVERY_FILE -> DELIVERY_TYPES.contains(mimeType);
        };
    }

    private String detectMimeType(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "image/png";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        if (bytes.length >= 5
                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-') {
            return "application/pdf";
        }
        if (bytes.length >= 4
                && bytes[0] == 'P' && bytes[1] == 'K'
                && ((bytes[2] == 0x03 && bytes[3] == 0x04) || (bytes[2] == 0x05 && bytes[3] == 0x06))) {
            return "application/zip";
        }
        if (isPlainUtf8Text(bytes)) {
            return "text/plain";
        }
        return null;
    }

    private boolean isPlainUtf8Text(byte[] bytes) {
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes));
        } catch (CharacterCodingException e) {
            return false;
        }
        for (byte b : bytes) {
            int unsigned = b & 0xFF;
            if (unsigned == 0x00 || (unsigned < 0x20 && unsigned != '\t' && unsigned != '\n' && unsigned != '\r')) {
                return false;
            }
        }
        return true;
    }

    public static String sanitizeFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "file";
        }
        String baseName = originalFilename.replace('\\', '/');
        int lastSlash = baseName.lastIndexOf('/');
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        String cleaned = baseName.replaceAll("[\\r\\n\"\\\\]", "_").trim();
        return cleaned.isEmpty() ? "file" : cleaned;
    }

    private String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private FileAsset buildAsset(ValidatedFile validated, FileCategory category) {
        boolean isPublic = isPublicCategory(category);
        CloudinaryStorageService.UploadResult uploaded = cloudinaryStorageService.upload(
                validated.bytes(), validated.fileName(), validated.contentType(), category, isPublic);

        FileAsset asset = new FileAsset();
        asset.setCategory(category);
        asset.setFileName(validated.fileName());
        asset.setContentType(validated.contentType());
        asset.setSizeBytes(validated.bytes().length);
        asset.setCloudinaryPublicId(uploaded.publicId());
        asset.setCloudinaryResourceType(uploaded.resourceType());
        asset.setUrl(uploaded.secureUrl());
        return asset;
    }

    private record ValidatedFile(String fileName, String contentType, byte[] bytes) {}
}
