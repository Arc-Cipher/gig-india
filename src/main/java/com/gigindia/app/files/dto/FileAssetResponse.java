package com.gigindia.app.files.dto;

import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import lombok.Getter;

import java.time.Instant;

/** Metadata only — never the raw bytes. Bytes are served separately via GET /api/files/{id}/content. */
@Getter
public class FileAssetResponse {
    private final Long id;
    private final FileCategory category;
    private final String fileName;
    private final String contentType;
    private final long sizeBytes;
    private final String url; // convenience: what the frontend should put in <img src> / <a href>
    private final Instant createdAt;

    public FileAssetResponse(FileAsset asset) {
        this.id = asset.getId();
        this.category = asset.getCategory();
        this.fileName = asset.getFileName();
        this.contentType = asset.getContentType();
        this.sizeBytes = asset.getSizeBytes();
        this.url = (asset.getUrl() != null && !asset.getUrl().isBlank())
                ? asset.getUrl()
                : "/api/files/" + asset.getId() + "/content";
        this.createdAt = asset.getCreatedAt();
    }
}
