package com.gigindia.app.identity.service;

import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.dto.UserResponse;
import com.gigindia.app.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public UserResponse getById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        return new UserResponse(user);
    }

    public UserResponse getCurrent(Long userId) {
        return getById(userId);
    }

    // TODO: updateProfile(userId, request) — fill in once frontend form fields are locked
}
