package com.gigindia.app.orders.dto;

import com.gigindia.app.orders.domain.GigOrder;
import com.gigindia.app.orders.domain.OrderStatus;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
public class OrderResponse {
    private final Long id;
    private final Long gigId;
    private final String gigTitle;
    private final Long gigPackageId;
    private final String packageTitle;
    private final Long clientId;
    private final String clientName;
    private final Long freelancerId;
    private final String freelancerName;
    private final OrderStatus status;
    private final BigDecimal amountInr;
    private final String requirements;
    private final int revisionsRemaining;
    private final Instant deliveryDueAt;
    private final Instant completedAt;
    private final Instant createdAt;

    public OrderResponse(GigOrder order) {
        this.id = order.getId();
        this.gigId = order.getGig().getId();
        this.gigTitle = order.getGig().getTitle();
        this.gigPackageId = order.getGigPackage().getId();
        this.packageTitle = order.getGigPackage().getTitle();
        this.clientId = order.getClient().getId();
        this.clientName = order.getClient().getFullName();
        this.freelancerId = order.getFreelancer().getId();
        this.freelancerName = order.getFreelancer().getFullName();
        this.status = order.getStatus();
        this.amountInr = order.getAmountInr();
        this.requirements = order.getRequirements();
        this.revisionsRemaining = order.getRevisionsRemaining();
        this.deliveryDueAt = order.getDeliveryDueAt();
        this.completedAt = order.getCompletedAt();
        this.createdAt = order.getCreatedAt();
    }
}
