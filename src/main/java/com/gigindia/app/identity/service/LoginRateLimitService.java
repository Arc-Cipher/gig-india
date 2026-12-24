package com.gigindia.app.identity.service;

import com.gigindia.app.common.exception.TooManyRequestsException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class LoginRateLimitService {

    private static final String EMAIL_PREFIX = "login_fail:email:";
    private static final String IP_PREFIX = "login_fail:ip:";

    private final StringRedisTemplate redisTemplate;

    @Value("${app.auth.rate-limit.max-attempts:5}")
    private int maxAttempts = 5;

    @Value("${app.auth.rate-limit.window-seconds:900}")
    private long windowSeconds = 900;

    public void checkNotRateLimited(String email, String clientIp) {
        if (isBlocked(emailKey(email)) || isBlocked(ipKey(clientIp))) {
            throw new TooManyRequestsException("Too many failed login attempts. Please try again later.");
        }
    }

    public void recordFailure(String email, String clientIp) {
        incrementKey(emailKey(email));
        incrementKey(ipKey(clientIp));
    }

    public void resetFailures(String email, String clientIp) {
        redisTemplate.delete(List.of(emailKey(email), ipKey(clientIp)));
    }

    private boolean isBlocked(String key) {
        String raw = redisTemplate.opsForValue().get(key);
        if (raw == null) {
            return false;
        }
        try {
            return Long.parseLong(raw) >= maxAttempts;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void incrementKey(String key) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
        }
    }

    private String emailKey(String email) {
        String normalized = email == null ? "unknown" : email.trim().toLowerCase(Locale.ROOT);
        return EMAIL_PREFIX + normalized;
    }

    private String ipKey(String clientIp) {
        String normalized = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
        return IP_PREFIX + normalized;
    }
}
