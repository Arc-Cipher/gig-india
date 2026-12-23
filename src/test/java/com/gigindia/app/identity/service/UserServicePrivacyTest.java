package com.gigindia.app.identity.service;

import com.gigindia.app.identity.domain.Role;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.dto.UserResponse;
import com.gigindia.app.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServicePrivacyTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User sampleUser() {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", 10L);
        u.setEmail("alice@example.com");
        u.setPhone("+91 9876543210");
        u.setFullName("Alice");
        u.setRole(Role.FREELANCER);
        return u;
    }

    @Test
    void getByIdHidesEmailAndPhoneForOtherUsersAndAnonymous() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(sampleUser()));

        UserResponse otherView = userService.getById(10L, 99L);
        assertNull(otherView.getEmail());
        assertNull(otherView.getPhone());
        assertEquals("Alice", otherView.getFullName());

        UserResponse anonView = userService.getById(10L, null);
        assertNull(anonView.getEmail());
        assertNull(anonView.getPhone());
    }

    @Test
    void getByIdIncludesEmailAndPhoneForSelf() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(sampleUser()));

        UserResponse selfView = userService.getById(10L, 10L);
        assertEquals("alice@example.com", selfView.getEmail());
        assertEquals("+91 9876543210", selfView.getPhone());
    }
}
