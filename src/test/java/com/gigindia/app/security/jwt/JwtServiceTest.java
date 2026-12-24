package com.gigindia.app.security.jwt;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void rejectsMissingOrShortSecret() {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secret", "too-short");
        assertThrows(IllegalStateException.class, service::validateSecret);

        ReflectionTestUtils.setField(service, "secret", "   ");
        assertThrows(IllegalStateException.class, service::validateSecret);
    }

    @Test
    void generatesAndValidatesTokenWithValidSecret() {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secret", "0123456789abcdef0123456789abcdef");
        ReflectionTestUtils.setField(service, "expirationMs", 60_000L);
        service.validateSecret();

        UserDetails user = new User("alice@example.com", "pw", List.of());
        String token = service.generateToken(user, Map.of("role", "CLIENT"));

        assertEquals("alice@example.com", service.extractEmail(token));
        assertTrue(service.isTokenValid(token, user));
    }
}
