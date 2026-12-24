package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import com.gigindia.app.files.repository.FileAssetRepository;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.orders.domain.Delivery;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.dto.DeliveryRequest;
import com.gigindia.app.orders.dto.DeliveryResponse;
import com.gigindia.app.orders.repository.DeliveryRepository;
import com.gigindia.app.orders.repository.RevisionRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceValidationTest {

    @Mock
    private DeliveryRepository deliveryRepository;
    @Mock
    private RevisionRequestRepository revisionRequestRepository;
    @Mock
    private OrderService orderService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private FileAssetRepository fileAssetRepository;

    @InjectMocks
    private DeliveryService deliveryService;

    private GigOrder sampleOrder(long orderId, long clientId, long freelancerId) {
        User client = new User();
        ReflectionTestUtils.setField(client, "id", clientId);
        User freelancer = new User();
        ReflectionTestUtils.setField(freelancer, "id", freelancerId);
        Gig gig = new Gig();
        gig.setTitle("Test Gig");
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", orderId);
        order.setClient(client);
        order.setFreelancer(freelancer);
        order.setGig(gig);
        return order;
    }

    @Test
    void rejectsJavascriptAndNonHttpsUrls() {
        when(orderService.getEntity(10L)).thenReturn(sampleOrder(10L, 1L, 2L));

        DeliveryRequest xss = new DeliveryRequest();
        xss.setMessage("Done");
        xss.setFileUrl("javascript:alert(1)");
        assertThrows(BadRequestException.class, () -> deliveryService.deliver(10L, 2L, xss));

        DeliveryRequest http = new DeliveryRequest();
        http.setMessage("Done");
        http.setFileUrl("http://example.com/file.zip");
        assertThrows(BadRequestException.class, () -> deliveryService.deliver(10L, 2L, http));
    }

    @Test
    void rejectsInternalFileUrlFromAnotherOrder() {
        when(orderService.getEntity(10L)).thenReturn(sampleOrder(10L, 1L, 2L));

        FileAsset otherOrderFile = new FileAsset();
        ReflectionTestUtils.setField(otherOrderFile, "id", 77L);
        otherOrderFile.setCategory(FileCategory.DELIVERY_FILE);
        otherOrderFile.setOrder(sampleOrder(99L, 3L, 4L));
        when(fileAssetRepository.findById(77L)).thenReturn(Optional.of(otherOrderFile));

        DeliveryRequest req = new DeliveryRequest();
        req.setMessage("Done");
        req.setFileUrl("/api/files/77/content");

        assertThrows(BadRequestException.class, () -> deliveryService.deliver(10L, 2L, req));
    }

    @Test
    void acceptsValidHttpsUrlAndOwnedDeliveryFileUrl() {
        GigOrder order = sampleOrder(10L, 1L, 2L);
        when(orderService.getEntity(10L)).thenReturn(order);
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(inv -> inv.getArgument(0));

        DeliveryRequest httpsReq = new DeliveryRequest();
        httpsReq.setMessage("Figma link");
        httpsReq.setFileUrl("  https://figma.com/file/abc  ");
        DeliveryResponse httpsRes = deliveryService.deliver(10L, 2L, httpsReq);
        assertEquals("https://figma.com/file/abc", httpsRes.getFileUrl());

        FileAsset ownedFile = new FileAsset();
        ReflectionTestUtils.setField(ownedFile, "id", 88L);
        ownedFile.setCategory(FileCategory.DELIVERY_FILE);
        ownedFile.setOrder(order);
        when(fileAssetRepository.findById(88L)).thenReturn(Optional.of(ownedFile));

        DeliveryRequest fileReq = new DeliveryRequest();
        fileReq.setMessage("Zip attached");
        fileReq.setFileUrl("/api/files/88/content");
        DeliveryResponse fileRes = deliveryService.deliver(10L, 2L, fileReq);
        assertEquals("/api/files/88/content", fileRes.getFileUrl());

        DeliveryRequest blankReq = new DeliveryRequest();
        blankReq.setMessage("No file");
        blankReq.setFileUrl("   ");
        DeliveryResponse blankRes = deliveryService.deliver(10L, 2L, blankReq);
        assertNull(blankRes.getFileUrl());
    }
}
