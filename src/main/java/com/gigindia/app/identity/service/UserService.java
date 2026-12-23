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

    public UserResponse getById(Long id, Long requesterId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        boolean isSelf = requesterId != null && requesterId.equals(id);
        return isSelf ? new UserResponse(user) : UserResponse.publicView(user);
    }

    public UserResponse getCurrent(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        return new UserResponse(user);
    }

    // TODO: updateProfile(userId, request) — fill in once frontend form fields are locked
}
