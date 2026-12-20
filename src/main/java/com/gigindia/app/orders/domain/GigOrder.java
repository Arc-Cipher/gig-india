package com.gigindia.app.orders.domain;

import com.gigindia.app.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.domain.GigPackage;

import java.math.BigDecimal;
import java.time.Instant;

// Named GigOrder because "Order" is a reserved word in JPQL/SQL.
@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class GigOrder extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gig_id", nullable = false)
    private Gig gig;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gig_package_id", nullable = false)
    private GigPackage gigPackage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "freelancer_id", nullable = false)
    private User freelancer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    /** Price snapshot in INR at the time of ordering */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amountInr;

    @Column(length = 3000)
    private String requirements;

    private int revisionsRemaining;

    private Instant deliveryDueAt;

    private Instant completedAt;
}
