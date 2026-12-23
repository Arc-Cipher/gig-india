package com.gigindia.app.identity.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.repository.FileAssetRepository;
import com.gigindia.app.identity.domain.FreelancerProfile;
import com.gigindia.app.identity.domain.PortfolioItem;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.dto.PortfolioItemResponse;
import com.gigindia.app.identity.repository.FreelancerProfileRepository;
import com.gigindia.app.identity.repository.PortfolioItemRepository;
import com.gigindia.app.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FreelancerProfilePortfolioTest {

    @Mock
    private FreelancerProfileRepository profileRepository;
    @Mock
    private PortfolioItemRepository portfolioItemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FileAssetRepository fileAssetRepository;

    @InjectMocks
    private FreelancerProfileService service;

    private User user(long id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private PortfolioItem ownedItem(long ownerId, long itemId) {
        FreelancerProfile profile = new FreelancerProfile();
        profile.setUser(user(ownerId));
        PortfolioItem item = new PortfolioItem();
        ReflectionTestUtils.setField(item, "id", itemId);
        item.setProfile(profile);
        item.setTitle("Sample");
        return item;
    }

    @Test
    void rejectsNullFileId() {
        assertThrows(BadRequestException.class, () -> service.setPortfolioItemImage(1L, 10L, null));
    }

    @Test
    void rejectsFileOwnedByAnotherUser() {
        PortfolioItem item = ownedItem(1L, 10L);
        FileAsset otherUsersFile = new FileAsset();
        ReflectionTestUtils.setField(otherUsersFile, "id", 99L);
        otherUsersFile.setCategory(FileCategory.PORTFOLIO_IMAGE);
        otherUsersFile.setOwnerUser(user(2L));

        when(portfolioItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(fileAssetRepository.findById(99L)).thenReturn(Optional.of(otherUsersFile));

        assertThrows(AccessDeniedException.class, () -> service.setPortfolioItemImage(1L, 10L, 99L));
    }

    @Test
    void rejectsWrongCategoryFile() {
        PortfolioItem item = ownedItem(1L, 10L);
        FileAsset docFile = new FileAsset();
        ReflectionTestUtils.setField(docFile, "id", 50L);
        docFile.setCategory(FileCategory.DELIVERY_FILE);
        docFile.setOwnerUser(user(1L));

        when(portfolioItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(fileAssetRepository.findById(50L)).thenReturn(Optional.of(docFile));

        assertThrows(BadRequestException.class, () -> service.setPortfolioItemImage(1L, 10L, 50L));
    }

    @Test
    void attachesOwnedPortfolioImage() {
        PortfolioItem item = ownedItem(1L, 10L);
        FileAsset image = new FileAsset();
        ReflectionTestUtils.setField(image, "id", 77L);
        image.setCategory(FileCategory.PORTFOLIO_IMAGE);
        image.setOwnerUser(user(1L));

        when(portfolioItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(fileAssetRepository.findById(77L)).thenReturn(Optional.of(image));

        PortfolioItemResponse response = service.setPortfolioItemImage(1L, 10L, 77L);
        assertEquals("/api/files/77/content", response.getImageUrl());
    }
}
