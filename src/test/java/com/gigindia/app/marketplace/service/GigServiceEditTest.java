package com.gigindia.app.marketplace.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.domain.Category;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.domain.GigPackage;
import com.gigindia.app.marketplace.domain.PackageTier;
import com.gigindia.app.marketplace.dto.GigCreateRequest;
import com.gigindia.app.marketplace.dto.GigPackageRequest;
import com.gigindia.app.marketplace.dto.GigResponse;
import com.gigindia.app.marketplace.repository.GigRepository;
import com.gigindia.app.orders.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GigServiceEditTest {

    @Mock
    private GigRepository gigRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CategoryService categoryService;
    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private GigService gigService;

    private Gig existingGig(long gigId, long sellerId) {
        User seller = new User();
        ReflectionTestUtils.setField(seller, "id", sellerId);
        seller.setFullName("Seller");
        Category cat = new Category();
        ReflectionTestUtils.setField(cat, "id", 1L);
        cat.setName("Tech");

        Gig gig = new Gig();
        ReflectionTestUtils.setField(gig, "id", gigId);
        gig.setSeller(seller);
        gig.setCategory(cat);
        gig.setTitle("Old Title");
        gig.setDescription("Old Desc");

        GigPackage basic = new GigPackage();
        ReflectionTestUtils.setField(basic, "id", 11L);
        basic.setGig(gig);
        basic.setTier(PackageTier.BASIC);
        basic.setTitle("Old Basic");
        basic.setPriceInr(BigDecimal.valueOf(500));
        basic.setDeliveryDays(2);
        basic.setRevisions(1);
        gig.getPackages().add(basic);
        return gig;
    }

    private GigCreateRequest updateRequest(List<GigPackageRequest> packages) {
        GigCreateRequest req = new GigCreateRequest();
        req.setTitle("New Title");
        req.setDescription("New Desc");
        req.setCategoryId(2L);
        req.setTags(Set.of("spring", "react"));
        req.setPackages(packages);
        return req;
    }

    private GigPackageRequest pkgReq(PackageTier tier, String title, int price) {
        GigPackageRequest p = new GigPackageRequest();
        p.setTier(tier);
        p.setTitle(title);
        p.setDescription("Updated");
        p.setPriceInr(BigDecimal.valueOf(price));
        p.setDeliveryDays(3);
        p.setRevisions(2);
        return p;
    }

    @Test
    void rejectsNonOwner() {
        when(gigRepository.findById(5L)).thenReturn(Optional.of(existingGig(5L, 10L)));
        assertThrows(UnauthorizedException.class,
                () -> gigService.update(5L, 99L, updateRequest(List.of(pkgReq(PackageTier.BASIC, "B", 1000)))));
    }

    @Test
    void updatesFieldsAndPackagesInPlace() {
        Gig gig = existingGig(5L, 10L);
        Category newCat = new Category();
        ReflectionTestUtils.setField(newCat, "id", 2L);
        newCat.setName("Design");

        when(gigRepository.findById(5L)).thenReturn(Optional.of(gig));
        when(categoryService.getEntityById(2L)).thenReturn(newCat);

        GigResponse res = gigService.update(5L, 10L, updateRequest(List.of(
                pkgReq(PackageTier.BASIC, "New Basic", 1200),
                pkgReq(PackageTier.STANDARD, "New Standard", 2400)
        )));

        assertEquals("New Title", res.getTitle());
        assertEquals("Design", res.getCategoryName());
        assertEquals(2, res.getPackages().size());
        assertEquals(11L, res.getPackages().get(0).getId());
    }

    @Test
    void blocksRemovingPackageThatHasExistingOrders() {
        Gig gig = existingGig(5L, 10L);
        Category cat = gig.getCategory();
        when(gigRepository.findById(5L)).thenReturn(Optional.of(gig));
        when(categoryService.getEntityById(2L)).thenReturn(cat);
        when(orderRepository.existsByGigPackageId(11L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> gigService.update(5L, 10L, updateRequest(List.of(
                pkgReq(PackageTier.STANDARD, "Only Standard", 2400)
        ))));
    }
}
