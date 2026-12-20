package com.gigindia.app.files.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.dto.FileAssetResponse;
import com.gigindia.app.files.service.FileAssetService;
import com.gigindia.app.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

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

    /** Serves the raw bytes — this is what an <img src> or <a href> should point at. Public: gig images and avatars need to render for anyone browsing. */
    @GetMapping("/{id}/content")
    public ResponseEntity<byte[]> content(@PathVariable Long id) {
        FileAsset asset = fileAssetService.getRawById(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(asset.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + asset.getFileName() + "\"")
                .body(asset.getData());
    }

    @GetMapping("/users/{userId}")
    public ApiResponse<List<FileAssetResponse>> forUser(@PathVariable Long userId,
                                                         @RequestParam FileCategory category) {
        return ApiResponse.success(fileAssetService.getForUser(userId, category));
    }

    @GetMapping("/gigs/{gigId}")
    public ApiResponse<List<FileAssetResponse>> forGig(@PathVariable Long gigId) {
        return ApiResponse.success(fileAssetService.getForGig(gigId));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal CustomUserDetails principal, @PathVariable Long id) {
        fileAssetService.delete(id, principal.getId());
        return ApiResponse.success(null);
    }
}
