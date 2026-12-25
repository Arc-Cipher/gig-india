package com.gigindia.app.orders.service;

import com.gigindia.app.common.exception.BadRequestException;
import com.gigindia.app.orders.domain.OrderStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderStateMachineTest {

    private final OrderStateMachine stateMachine = new OrderStateMachine();

    @Test
    void allowsHappyPathAndRevisionTransitions() {
        assertDoesNotThrow(() -> stateMachine.assertTransitionAllowed(OrderStatus.PENDING_PAYMENT, OrderStatus.PLACED));
        assertDoesNotThrow(() -> stateMachine.assertTransitionAllowed(OrderStatus.PLACED, OrderStatus.IN_PROGRESS));
        assertDoesNotThrow(() -> stateMachine.assertTransitionAllowed(OrderStatus.IN_PROGRESS, OrderStatus.DELIVERED));
        assertDoesNotThrow(() -> stateMachine.assertTransitionAllowed(OrderStatus.DELIVERED, OrderStatus.REVISION));
        assertDoesNotThrow(() -> stateMachine.assertTransitionAllowed(OrderStatus.REVISION, OrderStatus.DELIVERED));
        assertDoesNotThrow(() -> stateMachine.assertTransitionAllowed(OrderStatus.DELIVERED, OrderStatus.COMPLETED));
    }

    @Test
    void rejectsTerminalAndSkippedTransitions() {
        assertThrows(BadRequestException.class,
                () -> stateMachine.assertTransitionAllowed(OrderStatus.PENDING_PAYMENT, OrderStatus.DELIVERED));
        assertThrows(BadRequestException.class,
                () -> stateMachine.assertTransitionAllowed(OrderStatus.PLACED, OrderStatus.COMPLETED));
        assertThrows(BadRequestException.class,
                () -> stateMachine.assertTransitionAllowed(OrderStatus.COMPLETED, OrderStatus.CANCELLED));
        assertThrows(BadRequestException.class,
                () -> stateMachine.assertTransitionAllowed(OrderStatus.CANCELLED, OrderStatus.PLACED));
    }
}
