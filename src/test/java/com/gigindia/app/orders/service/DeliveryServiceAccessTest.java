package com.gigindia.app.orders.service;

import com.gigindia.app.communication.service.NotificationService;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.orders.domain.Delivery;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.dto.DeliveryResponse;
import com.gigindia.app.orders.repository.DeliveryRepository;
import com.gigindia.app.orders.repository.RevisionRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceAccessTest {

    @Mock
    private DeliveryRepository deliveryRepository;
    @Mock
    private RevisionRequestRepository revisionRequestRepository;
    @Mock
    private OrderService orderService;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private DeliveryService deliveryService;

    private GigOrder order(long orderId, long clientId, long freelancerId) {
        User client = new User();
        ReflectionTestUtils.setField(client, "id", clientId);
        User freelancer = new User();
        ReflectionTestUtils.setField(freelancer, "id", freelancerId);
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", orderId);
        order.setClient(client);
        order.setFreelancer(freelancer);
        return order;
    }

    @Test
    void getForOrderRejectsNonParticipant() {
        when(orderService.getEntity(10L)).thenReturn(order(10L, 1L, 2L));

        assertThrows(AccessDeniedException.class, () -> deliveryService.getForOrder(10L, 99L));
        verifyNoInteractions(deliveryRepository);
    }

    @Test
    void getForOrderAllowsClientAndFreelancer() {
        GigOrder order = order(10L, 1L, 2L);
        Delivery delivery = new Delivery();
        ReflectionTestUtils.setField(delivery, "id", 55L);
        delivery.setOrder(order);
        delivery.setMessage("Done");

        when(orderService.getEntity(10L)).thenReturn(order);
        when(deliveryRepository.findByOrderIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(delivery));

        List<DeliveryResponse> clientView = deliveryService.getForOrder(10L, 1L);
        List<DeliveryResponse> freelancerView = deliveryService.getForOrder(10L, 2L);

        assertEquals(1, clientView.size());
        assertEquals(1, freelancerView.size());
    }
}
