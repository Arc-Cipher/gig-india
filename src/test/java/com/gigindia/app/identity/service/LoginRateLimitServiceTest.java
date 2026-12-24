package com.gigindia.app.identity.service;

import com.gigindia.app.common.exception.TooManyRequestsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginRateLimitServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;

    private LoginRateLimitService service;

    @BeforeEach
    void setUp() {
        service = new LoginRateLimitService(redisTemplate);
        ReflectionTestUtils.setField(service, "maxAttempts", 5);
        ReflectionTestUtils.setField(service, "windowSeconds", 900L);
    }

    @Test
    void allowsLoginBelowLimit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("login_fail:email:alice@example.com")).thenReturn("4");
        when(valueOps.get("login_fail:ip:1.2.3.4")).thenReturn(null);

        assertDoesNotThrow(() -> service.checkNotRateLimited("Alice@Example.com", "1.2.3.4"));
    }

    @Test
    void blocksLoginAtEmailOrIpLimit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("login_fail:email:alice@example.com")).thenReturn("5");

        assertThrows(TooManyRequestsException.class,
                () -> service.checkNotRateLimited("alice@example.com", "1.2.3.4"));
    }

    @Test
    void recordFailureIncrementsAndSetsExpiryOnFirstFailure() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment("login_fail:email:alice@example.com")).thenReturn(1L);
        when(valueOps.increment("login_fail:ip:1.2.3.4")).thenReturn(2L);

        service.recordFailure("Alice@Example.com", "1.2.3.4");

        verify(redisTemplate).expire("login_fail:email:alice@example.com", Duration.ofSeconds(900));
    }

    @Test
    void resetFailuresDeletesBothKeys() {
        service.resetFailures("Alice@Example.com", "1.2.3.4");

        verify(redisTemplate).delete(List.of("login_fail:email:alice@example.com", "login_fail:ip:1.2.3.4"));
    }
}
