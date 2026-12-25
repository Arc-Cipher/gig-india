package com.gigindia.app.files.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.dto.FileAssetResponse;
import com.gigindia.app.files.service.FileAssetService;
import com.gigindia.app.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileAssetController {

    private final FileAssetService fileAssetService;

    /** Avatar / portfolio image / portfolio doc — always tied to the logged-in user. */
    @PostMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileAssetResponse> uploadMine(@AuthenticationPrincipal CustomUserDetails principal,
                                                      @RequestParam FileCategory category,
                                                      @RequestParam("file") MultipartFile file) {
        return ApiResponse.success("Uploaded", fileAssetService.uploadUserFile(principal.getId(), category, file));
    }

    /** Gig image — tied to a gig, only the gig's owner may upload. */
    @PostMapping(value = "/gigs/{gigId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileAssetResponse> uploadGigImage(@AuthenticationPrincipal CustomUserDetails principal,
                                                          @PathVariable Long gigId,
                                                          @RequestParam("file") MultipartFile file) {
        return ApiResponse.success("Uploaded", fileAssetService.uploadGigImage(gigId, principal.getId(), file));
    }

    /** Delivery file — tied to an order, only the order's freelancer may upload. */
    @PostMapping(value = "/orders/{orderId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FileAssetResponse> uploadDeliveryFile(@AuthenticationPrincipal CustomUserDetails principal,
                                                             @PathVariable Long orderId,
                                                             @RequestParam("file") MultipartFile file) {
        return ApiResponse.success("Uploaded", fileAssetService.uploadDeliveryFile(orderId, principal.getId(), file));
    }

    /** Redirects to Cloudinary public URL or a short-lived signed URL for private files. */
    @GetMapping("/{id}/content")
    public ResponseEntity<Void> content(@AuthenticationPrincipal CustomUserDetails principal,
                                        @PathVariable Long id) {
        Long requesterId = principal != null ? principal.getId() : null;
        String targetUrl = fileAssetService.resolveAccessUrl(id, requesterId);
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(targetUrl))
                .header("Cache-Control", "no-store")
                .build();
    }

    /** Returns a short-lived signed download URL for authorized callers (used by frontend for private downloads). */
    @GetMapping("/{id}/signed-url")
    public ApiResponse<Map<String, String>> signedUrl(@AuthenticationPrincipal CustomUserDetails principal,
                                                      @PathVariable Long id) {
        Long requesterId = principal != null ? principal.getId() : null;
        return ApiResponse.success(Map.of("url", fileAssetService.resolveAccessUrl(id, requesterId)));
    }

    @GetMapping("/users/{userId}")
    public ApiResponse<List<FileAssetResponse>> forUser(@AuthenticationPrincipal CustomUserDetails principal,
                                                        @PathVariable Long userId,
                                                        @RequestParam FileCategory category) {
        Long requesterId = principal != null ? principal.getId() : null;
        return ApiResponse.success(fileAssetService.getForUser(userId, category, requesterId));
    }

    @GetMapping("/gigs/{gigId}")
    public ApiResponse<List<FileAssetResponse>> forGig(@PathVariable Long gigId) {
        return ApiResponse.success(fileAssetService.getForGig(gigId));
    }

    @GetMapping("/orders/{orderId}")
    public ApiResponse<List<FileAssetResponse>> forOrder(@AuthenticationPrincipal CustomUserDetails principal,
                                                         @PathVariable Long orderId) {
        return ApiResponse.success(fileAssetService.getForOrder(orderId, principal.getId()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id) {
        fileAssetService.delete(id, principal.getId());
        return ApiResponse.success(null);
    }
}
