package com.gigindia.app.communication.websocket;

import com.gigindia.app.security.jwt.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtChannelInterceptorTest {

    @Mock
    private JwtService jwtService;
    @Mock
    private UserDetailsService userDetailsService;
    @Mock
    private MessageChannel channel;

    @InjectMocks
    private JwtChannelInterceptor interceptor;

    private Message<byte[]> connectMessage(String authHeader) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        if (authHeader != null) {
            accessor.addNativeHeader("Authorization", authHeader);
        }
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @Test
    void connectWithoutAuthorizationHeaderIsRejected() {
        assertThrows(MessageDeliveryException.class, () -> interceptor.preSend(connectMessage(null), channel));
    }

    @Test
    void connectWithMalformedHeaderIsRejected() {
        assertThrows(MessageDeliveryException.class, () -> interceptor.preSend(connectMessage("Basic abc"), channel));
        assertThrows(MessageDeliveryException.class, () -> interceptor.preSend(connectMessage("Bearer   "), channel));
    }

    @Test
    void connectWithExpiredTokenIsRejected() {
        when(jwtService.extractEmail("expired"))
                .thenThrow(new ExpiredJwtException(null, null, "Token expired"));

        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Bearer expired"), channel));
    }

    @Test
    void connectWithInvalidTokenIsRejected() {
        UserDetails user = new User("alice@example.com", "pw", List.of());
        when(jwtService.extractEmail("bad")).thenReturn("alice@example.com");
        when(userDetailsService.loadUserByUsername("alice@example.com")).thenReturn(user);
        when(jwtService.isTokenValid("bad", user)).thenReturn(false);

        assertThrows(MessageDeliveryException.class,
                () -> interceptor.preSend(connectMessage("Bearer bad"), channel));
    }

    @Test
    void connectWithValidTokenSetsSessionPrincipal() {
        UserDetails user = new User("alice@example.com", "pw", List.of());
        when(jwtService.extractEmail("good")).thenReturn("alice@example.com");
        when(userDetailsService.loadUserByUsername("alice@example.com")).thenReturn(user);
        when(jwtService.isTokenValid("good", user)).thenReturn(true);

        Message<?> msg = connectMessage("Bearer good");
        Message<?> result = interceptor.preSend(msg, channel);

        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(result);
        assertNotNull(accessor.getUser());
        assertEquals("alice@example.com", accessor.getUser().getName());
    }
}
