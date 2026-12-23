package com.gigindia.app.communication.websocket;

import com.gigindia.app.security.jwt.JwtService;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/**
 * Validates the JWT on the STOMP CONNECT frame (sent as an "Authorization: Bearer <token>"
 * STOMP header by the frontend client, e.g. stompjs connectHeaders). The WebSocket HTTP
 * handshake itself stays public (see SecurityConfig's /ws/** permitAll) — this is where
 * the actual auth happens, and it's what makes convertAndSendToUser(email, ...) work,
 * since it sets the STOMP session's Principal to the authenticated user.
 */
@Component
@RequiredArgsConstructor
public class JwtChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(message, accessor);
        }
        return message;
    }

    private void authenticateConnect(Message<?> message, StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new MessageDeliveryException(message, "Missing Authorization Bearer token on CONNECT");
        }

        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new MessageDeliveryException(message, "Missing JWT token on CONNECT");
        }

        try {
            String email = jwtService.extractEmail(token);
            if (email == null || email.isBlank()) {
                throw new MessageDeliveryException(message, "Invalid JWT token on CONNECT");
            }

            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            if (!userDetails.isEnabled() || !jwtService.isTokenValid(token, userDetails)) {
                throw new MessageDeliveryException(message, "Invalid or expired JWT token on CONNECT");
            }

            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities());
            accessor.setUser(authToken); // becomes the STOMP session Principal
        } catch (JwtException | UsernameNotFoundException | IllegalArgumentException ex) {
            throw new MessageDeliveryException(message, "Invalid or expired JWT token on CONNECT", ex);
        }
    }
}
