package com.gigindia.app.marketplace.service;

import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.marketplace.domain.Category;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.domain.GigStatus;
import com.gigindia.app.marketplace.dto.GigResponse;
import com.gigindia.app.marketplace.repository.GigRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GigServicePublicVisibilityTest {

    @Mock
    private GigRepository gigRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private GigService gigService;

    private Gig gig(long id, long sellerId, GigStatus status) {
        User seller = new User();
        ReflectionTestUtils.setField(seller, "id", sellerId);
        seller.setFullName("Seller");
        Category cat = new Category();
        ReflectionTestUtils.setField(cat, "id", 1L);
        cat.setName("Tech");

        Gig g = new Gig();
        ReflectionTestUtils.setField(g, "id", id);
        g.setSeller(seller);
        g.setCategory(cat);
        g.setTitle("Gig " + id);
        g.setStatus(status);
        return g;
    }

    @Test
    void bySellerShowsOnlyActiveGigsToPublicAndAllToOwner() {
        when(gigRepository.findBySellerId(10L)).thenReturn(List.of(
                gig(1L, 10L, GigStatus.ACTIVE),
                gig(2L, 10L, GigStatus.DRAFT),
                gig(3L, 10L, GigStatus.PAUSED)
        ));

        List<GigResponse> anonView = gigService.getBySeller(10L, null);
        assertEquals(1, anonView.size());
        assertEquals(1L, anonView.get(0).getId());

        List<GigResponse> ownerView = gigService.getBySeller(10L, 10L);
        assertEquals(3, ownerView.size());
    }
}
