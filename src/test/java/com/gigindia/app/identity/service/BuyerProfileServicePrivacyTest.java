package com.gigindia.app.identity.service;

import com.gigindia.app.identity.domain.BuyerProfile;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.dto.BuyerProfileResponse;
import com.gigindia.app.identity.repository.BuyerProfileRepository;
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
class BuyerProfileServicePrivacyTest {

    @Mock
    private BuyerProfileRepository buyerProfileRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BuyerProfileService service;

    private BuyerProfile sampleProfile() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 20L);
        user.setFullName("Rahul");
        user.setEmail("rahul@example.com");
        user.setPhone("+91 9822011223");

        BuyerProfile profile = new BuyerProfile();
        profile.setUser(user);
        profile.setCompanyName("TechCorp");
        profile.setGstNumber("27AABCT1332L1ZG");
        return profile;
    }

    @Test
    void hidesPrivateFieldsForOtherUsers() {
        when(buyerProfileRepository.findByUserId(20L)).thenReturn(Optional.of(sampleProfile()));

        BuyerProfileResponse res = service.getByUserId(20L, 99L);
        assertNull(res.getEmail());
        assertNull(res.getPhone());
        assertNull(res.getGstNumber());
        assertEquals("TechCorp", res.getCompanyName());
    }

    @Test
    void includesPrivateFieldsForOwner() {
        when(buyerProfileRepository.findByUserId(20L)).thenReturn(Optional.of(sampleProfile()));

        BuyerProfileResponse res = service.getByUserId(20L, 20L);
        assertEquals("rahul@example.com", res.getEmail());
        assertEquals("+91 9822011223", res.getPhone());
        assertEquals("27AABCT1332L1ZG", res.getGstNumber());
    }
}
