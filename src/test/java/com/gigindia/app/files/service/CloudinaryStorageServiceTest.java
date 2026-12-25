package com.gigindia.app.files.service;

import com.gigindia.app.common.config.CloudinaryProperties;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class CloudinaryStorageServiceTest {

    @Test
    void generatesShortLivedSignedDownloadUrl() {
        CloudinaryProperties props = new CloudinaryProperties();
        props.setCloudName("demo-cloud");
        props.setApiKey("123456");
        props.setApiSecret("supersecret");
        props.setSignedUrlTtlSeconds(300);

        CloudinaryStorageService service = new CloudinaryStorageService(props, mock(RestTemplate.class));
        CloudinaryStorageService.SignedUrlResult result =
                service.generateSignedDownloadUrl("gigindia/delivery_file/file1", "raw");

        assertTrue(result.url().startsWith("https://api.cloudinary.com/v1_1/demo-cloud/raw/download?"));
        assertTrue(result.url().contains("type=authenticated"));
        assertTrue(result.url().contains("attachment=true"));
        assertTrue(result.url().contains("signature="));
        assertTrue(result.url().contains("expires_at=" + result.expiresAtEpochSeconds()));
    }
}
