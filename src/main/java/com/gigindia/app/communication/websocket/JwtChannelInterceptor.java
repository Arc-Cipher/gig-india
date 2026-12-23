package com.gigindia.app.communication.websocket;

import com.gigindia.app.orders.repository.OrderRepository;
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

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private static final Pattern ORDER_CHAT_TOPIC = Pattern.compile("^/topic/orders/(\\d+)/chat$");
    private static final Pattern ORDER_CHAT_SEND = Pattern.compile("^/app/orders/(\\d+)/chat$");
    private static final String USER_NOTIFICATIONS_DEST = "/user/queue/notifications";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final OrderRepository orderRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(message, accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscribe(message, accessor);
        } else if (StompCommand.SEND.equals(accessor.getCommand())) {
            authorizeSend(message, accessor);
        }
        return message;
    }

    private void authorizeSend(Message<?> message, StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new MessageDeliveryException(message, "Authentication required to send messages");
        }

        String destination = accessor.getDestination();
        if (destination == null || destination.isBlank()) {
            throw new MessageDeliveryException(message, "Message destination is required");
        }

        if (destination.startsWith("/topic/") || destination.startsWith("/queue/") || destination.startsWith("/user/")) {
            throw new MessageDeliveryException(message, "Clients may not send directly to broker destinations");
        }

        Matcher matcher = ORDER_CHAT_SEND.matcher(destination);
        if (!matcher.matches()) {
            throw new MessageDeliveryException(message, "Send destination not allowed");
        }
    }

    private void authorizeSubscribe(Message<?> message, StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new MessageDeliveryException(message, "Authentication required to subscribe");
        }

        String destination = accessor.getDestination();
        if (destination == null || destination.isBlank()) {
            throw new MessageDeliveryException(message, "Subscription destination is required");
        }

        if (USER_NOTIFICATIONS_DEST.equals(destination)) {
            return;
        }

        Matcher matcher = ORDER_CHAT_TOPIC.matcher(destination);
        if (matcher.matches()) {
            long orderId;
            try {
                orderId = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException ex) {
                throw new MessageDeliveryException(message, "Invalid order id in subscription destination", ex);
            }
            if (!orderRepository.isParticipant(orderId, principal.getName())) {
                throw new MessageDeliveryException(message, "You are not allowed to subscribe to this order chat");
            }
            return;
        }

        throw new MessageDeliveryException(message, "Subscription destination not allowed");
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
