package com.gigindia.app.files.service;

import com.gigindia.app.common.config.CloudinaryProperties;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class CloudinaryStorageServiceTest {

    @Test
    void generatesShortLivedSignedDownloadUrl() throws Exception {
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

        Matcher tsMatcher = Pattern.compile("timestamp=(\\d+)").matcher(result.url());
        Matcher sigMatcher = Pattern.compile("signature=([0-9a-f]+)").matcher(result.url());
        assertTrue(tsMatcher.find());
        assertTrue(sigMatcher.find());

        String expectedToSign = "attachment=true&expires_at=" + result.expiresAtEpochSeconds()
                + "&public_id=gigindia/delivery_file/file1&timestamp=" + tsMatcher.group(1)
                + "&type=authenticatedsupersecret";
        byte[] digest = MessageDigest.getInstance("SHA-1").digest(expectedToSign.getBytes(StandardCharsets.UTF_8));
        StringBuilder expectedSig = new StringBuilder();
        for (byte b : digest) expectedSig.append(String.format("%02x", b));
        assertEquals(expectedSig.toString(), sigMatcher.group(1));
    }
}
