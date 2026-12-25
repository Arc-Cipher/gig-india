package com.gigindia.app.communication.service;

import com.gigindia.app.common.exception.UnauthorizedException;
import com.gigindia.app.communication.repository.ChatMessageRepository;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.identity.repository.UserRepository;
import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatMessageRepository chatMessageRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ChatService chatService;

    private GigOrder order(long clientId, long freelancerId) {
        User client = new User();
        ReflectionTestUtils.setField(client, "id", clientId);
        User freelancer = new User();
        ReflectionTestUtils.setField(freelancer, "id", freelancerId);
        GigOrder order = new GigOrder();
        ReflectionTestUtils.setField(order, "id", 10L);
        order.setClient(client);
        order.setFreelancer(freelancer);
        return order;
    }

    @Test
    void historyRejectsNonParticipant() {
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order(1L, 2L)));

        assertThrows(UnauthorizedException.class,
                () -> chatService.history(10L, 99L, PageRequest.of(0, 50)));
        verifyNoInteractions(chatMessageRepository);
    }

    @Test
    void sendRejectsNonParticipant() {
        User outsider = new User();
        ReflectionTestUtils.setField(outsider, "id", 99L);
        outsider.setEmail("eve@example.com");

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order(1L, 2L)));
        when(userRepository.findByEmail("eve@example.com")).thenReturn(Optional.of(outsider));

        assertThrows(UnauthorizedException.class,
                () -> chatService.send(10L, "eve@example.com", "hello"));
        verifyNoInteractions(chatMessageRepository, messagingTemplate);
    }
}
