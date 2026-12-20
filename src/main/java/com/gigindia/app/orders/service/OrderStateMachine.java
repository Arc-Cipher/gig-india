package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.orders.domain.OrderStatus;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

import static com.gigindia.app.orders.domain.OrderStatus.*;

/**
 * Single source of truth for which order-status transitions are legal.
 * Nothing outside this class should set GigOrder.status directly.
 */
@Component
public class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            PENDING_PAYMENT, Set.of(PLACED, CANCELLED),
            PLACED,          Set.of(IN_PROGRESS, CANCELLED),
            IN_PROGRESS,     Set.of(DELIVERED, CANCELLED),
            DELIVERED,       Set.of(COMPLETED, REVISION, CANCELLED),
            REVISION,        Set.of(DELIVERED, CANCELLED),
            COMPLETED,       Set.of(),  // terminal
            CANCELLED,       Set.of()   // terminal
    );

    public void assertTransitionAllowed(OrderStatus from, OrderStatus to) {
        if (!TRANSITIONS.getOrDefault(from, Set.of()).contains(to)) {
            throw new BadRequestException(
                    "Cannot move order from " + from + " to " + to);
        }
    }
}
