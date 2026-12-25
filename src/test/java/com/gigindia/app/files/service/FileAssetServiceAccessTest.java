package com.gigindia.app.files.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.repository.FileAssetRepository;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.repository.GigRepository;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileAssetServiceAccessTest {

    @Mock
    private FileAssetRepository fileAssetRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private GigRepository gigRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CloudinaryStorageService cloudinaryStorageService;

    @InjectMocks
    private FileAssetService fileAssetService;

    private User user(long id) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private GigOrder order(long id, long clientId, long freelancerId) {
        GigOrder o = new GigOrder();
        ReflectionTestUtils.setField(o, "id", id);
        o.setClient(user(clientId));
        o.setFreelancer(user(freelancerId));
        return o;
    }

    @Test
    void publicImagesAreAccessibleWithoutLogin() {
        FileAsset asset = new FileAsset();
        ReflectionTestUtils.setField(asset, "id", 1L);
        asset.setCategory(FileCategory.GIG_IMAGE);
        when(fileAssetRepository.findById(1L)).thenReturn(Optional.of(asset));

        assertEquals(asset, fileAssetService.getAuthorizedById(1L, null));
    }

    @Test
    void portfolioDocRequiresOwner() {
        FileAsset asset = new FileAsset();
        ReflectionTestUtils.setField(asset, "id", 2L);
        asset.setCategory(FileCategory.PORTFOLIO_DOC);
        asset.setOwnerUser(user(10L));
        when(fileAssetRepository.findById(2L)).thenReturn(Optional.of(asset));

        assertThrows(UnauthorizedException.class, () -> fileAssetService.getAuthorizedById(2L, null));
        assertThrows(AccessDeniedException.class, () -> fileAssetService.getAuthorizedById(2L, 99L));
        assertEquals(asset, fileAssetService.getAuthorizedById(2L, 10L));
    }

    @Test
    void deliveryFileRequiresOrderClientOrFreelancer() {
        FileAsset asset = new FileAsset();
        ReflectionTestUtils.setField(asset, "id", 3L);
        asset.setCategory(FileCategory.DELIVERY_FILE);
        asset.setOrder(order(50L, 1L, 2L));
        when(fileAssetRepository.findById(3L)).thenReturn(Optional.of(asset));

        assertThrows(UnauthorizedException.class, () -> fileAssetService.getAuthorizedById(3L, null));
        assertThrows(AccessDeniedException.class, () -> fileAssetService.getAuthorizedById(3L, 99L));
        assertEquals(asset, fileAssetService.getAuthorizedById(3L, 1L));
        assertEquals(asset, fileAssetService.getAuthorizedById(3L, 2L));
    }

    @Test
    void listUserFilesGuardsPrivateCategoryAndBlocksWrongCategories() {
        assertThrows(BadRequestException.class, () -> fileAssetService.getForUser(1L, FileCategory.GIG_IMAGE, 1L));
        assertThrows(BadRequestException.class, () -> fileAssetService.getForUser(1L, FileCategory.DELIVERY_FILE, 1L));
        assertThrows(UnauthorizedException.class, () -> fileAssetService.getForUser(1L, FileCategory.PORTFOLIO_DOC, null));
        assertThrows(AccessDeniedException.class, () -> fileAssetService.getForUser(1L, FileCategory.PORTFOLIO_DOC, 2L));

        when(fileAssetRepository.findByOwnerUserIdAndCategoryOrderByCreatedAtAsc(1L, FileCategory.PORTFOLIO_IMAGE))
                .thenReturn(List.of());
        assertEquals(0, fileAssetService.getForUser(1L, FileCategory.PORTFOLIO_IMAGE, null).size());
    }
}
