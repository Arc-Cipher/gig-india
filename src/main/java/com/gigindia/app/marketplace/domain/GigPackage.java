package com.gigindia.app.marketplace.domain;

import com.gigindia.app.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "gig_packages",
        uniqueConstraints = @UniqueConstraint(columnNames = {"gig_id", "tier"}))
@Getter
@Setter
@NoArgsConstructor
public class GigPackage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gig_id", nullable = false)
    private Gig gig;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PackageTier tier;

    @Column(nullable = false)
    private String title;

    @Column(length = 1000)
    private String description;

    /** Price in INR */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal priceInr;

    @Column(nullable = false)
    private int deliveryDays;

    private int revisions;
}
