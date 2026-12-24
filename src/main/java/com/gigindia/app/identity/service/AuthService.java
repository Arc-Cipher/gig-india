package com.gigindia.app.identity.service;

import com.gigindia.app.common.exception.ConflictException;
import com.gigindia.app.identity.domain.Role;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.dto.AuthResponse;
import com.gigindia.app.identity.dto.LoginRequest;
import com.gigindia.app.identity.dto.RegisterRequest;
import com.gigindia.app.identity.dto.UserResponse;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.security.CustomUserDetails;
import com.gigindia.app.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final LoginRateLimitService loginRateLimitService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("An account with this email already exists");
        }
        if (request.getRole() == Role.ADMIN) {
            throw new ConflictException("Cannot self-register as ADMIN");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setPhone(request.getPhone());
        user.setRole(request.getRole());
        userRepository.save(user);

        String token = jwtService.generateToken(new CustomUserDetails(user), Map.of(
                "role", user.getRole().name(),
                "userId", user.getId()
        ));

        return new AuthResponse(token, new UserResponse(user));
    }

    public AuthResponse login(LoginRequest request) {
        return login(request, "unknown");
    }

    public AuthResponse login(LoginRequest request, String clientIp) {
        loginRateLimitService.checkNotRateLimited(request.getEmail(), clientIp);

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        } catch (AuthenticationException ex) {
            loginRateLimitService.recordFailure(request.getEmail(), clientIp);
            throw ex;
        }

        loginRateLimitService.resetFailures(request.getEmail(), clientIp);

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalStateException("Authenticated user vanished"));

        String token = jwtService.generateToken(new CustomUserDetails(user), Map.of(
                "role", user.getRole().name(),
                "userId", user.getId()
        ));

        return new AuthResponse(token, new UserResponse(user));
    }
}
