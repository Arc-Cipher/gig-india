package com.gigindia.app.files.service;

import com.gigindia.app.common.config.CloudinaryProperties;
import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.files.domain.FileCategory;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CloudinaryStorageService {

    private static final String UPLOAD_URL_TEMPLATE = "https://api.cloudinary.com/v1_1/%s/%s/upload";
    private static final String DESTROY_URL_TEMPLATE = "https://api.cloudinary.com/v1_1/%s/%s/destroy";
    private static final String DOWNLOAD_URL_TEMPLATE = "https://api.cloudinary.com/v1_1/%s/%s/download";

    private final CloudinaryProperties properties;
    private final RestTemplate restTemplate;

    public UploadResult upload(byte[] bytes, String fileName, String contentType, FileCategory category, boolean isPublic) {
        assertConfigured();
        String resourceType = resolveResourceType(contentType);
        String deliveryType = isPublic ? "upload" : "authenticated";
        String folder = "gigindia/" + category.name().toLowerCase(Locale.ROOT);
        String timestamp = String.valueOf(Instant.now().getEpochSecond());

        Map<String, String> paramsToSign = new TreeMap<>();
        paramsToSign.put("folder", folder);
        paramsToSign.put("timestamp", timestamp);
        paramsToSign.put("type", deliveryType);
        String signature = sign(paramsToSign);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new NamedByteArrayResource(bytes, fileName));
        body.add("api_key", properties.getApiKey());
        body.add("folder", folder);
        body.add("timestamp", timestamp);
        body.add("type", deliveryType);
        body.add("signature", signature);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        String endpoint = String.format(UPLOAD_URL_TEMPLATE, properties.getCloudName(), resourceType);
        JsonNode response;
        try {
            response = restTemplate.postForObject(endpoint, new HttpEntity<>(body, headers), JsonNode.class);
        } catch (RestClientException ex) {
            throw new BadRequestException("Cloudinary upload failed: " + ex.getMessage());
        }

        if (response == null || !response.hasNonNull("public_id") || !response.hasNonNull("secure_url")) {
            throw new BadRequestException("Cloudinary upload returned an invalid response");
        }

        return new UploadResult(
                response.get("public_id").asString(),
                resourceType,
                isPublic ? response.get("secure_url").asString() : null
        );
    }

    public SignedUrlResult generateSignedDownloadUrl(String publicId, String resourceType) {
        assertConfigured();
        if (publicId == null || publicId.isBlank()) {
            throw new BadRequestException("File is missing Cloudinary public id");
        }
        String resolvedType = (resourceType == null || resourceType.isBlank()) ? "raw" : resourceType;
        long now = Instant.now().getEpochSecond();
        long expiresAt = now + properties.getSignedUrlTtlSeconds();

        Map<String, String> paramsToSign = new TreeMap<>();
        paramsToSign.put("attachment", "true");
        paramsToSign.put("expires_at", String.valueOf(expiresAt));
        paramsToSign.put("public_id", publicId);
        paramsToSign.put("timestamp", String.valueOf(now));
        paramsToSign.put("type", "authenticated");
        String signature = sign(paramsToSign);

        String baseUrl = String.format(DOWNLOAD_URL_TEMPLATE, properties.getCloudName(), resolvedType);
        String query = "api_key=" + encode(properties.getApiKey())
                + "&attachment=true"
                + "&expires_at=" + expiresAt
                + "&public_id=" + encode(publicId)
                + "&signature=" + encode(signature)
                + "&timestamp=" + now
                + "&type=authenticated";

        return new SignedUrlResult(baseUrl + "?" + query, expiresAt);
    }

    public void delete(String publicId, String resourceType) {
        if (publicId == null || publicId.isBlank() || !isConfigured()) {
            return;
        }
        String resolvedType = (resourceType == null || resourceType.isBlank()) ? "image" : resourceType;
        String timestamp = String.valueOf(Instant.now().getEpochSecond());

        Map<String, String> paramsToSign = new TreeMap<>();
        paramsToSign.put("public_id", publicId);
        paramsToSign.put("timestamp", timestamp);
        String signature = sign(paramsToSign);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("public_id", publicId);
        body.add("api_key", properties.getApiKey());
        body.add("timestamp", timestamp);
        body.add("signature", signature);

        String endpoint = String.format(DESTROY_URL_TEMPLATE, properties.getCloudName(), resolvedType);
        try {
            restTemplate.postForObject(endpoint, new HttpEntity<>(body), JsonNode.class);
        } catch (RestClientException ignored) {
            // Best-effort cleanup in Cloudinary when deleting DB record
        }
    }

    private String resolveResourceType(String contentType) {
        if (contentType != null && contentType.startsWith("image/")) {
            return "image";
        }
        return "raw";
    }

    private String sign(Map<String, String> sortedParams) {
        String toSign = sortedParams.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&")) + properties.getApiSecret();
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(toSign.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign Cloudinary request", e);
        }
    }

    private void assertConfigured() {
        if (!isConfigured()) {
            throw new BadRequestException("Cloudinary credentials are not configured");
        }
    }

    private boolean isConfigured() {
        return properties.getCloudName() != null && !properties.getCloudName().isBlank()
                && properties.getApiKey() != null && !properties.getApiKey().isBlank()
                && properties.getApiSecret() != null && !properties.getApiSecret().isBlank();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record UploadResult(String publicId, String resourceType, String secureUrl) {}

    public record SignedUrlResult(String url, long expiresAtEpochSeconds) {}

    private static class NamedByteArrayResource extends ByteArrayResource {
        private final String filename;

        NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
