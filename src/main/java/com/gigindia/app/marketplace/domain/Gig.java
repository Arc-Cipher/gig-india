package com.gigindia.app.marketplace.domain;

import com.gigindia.app.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import com.gigindia.app.identity.domain.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "gigs")
@Getter
@Setter
@NoArgsConstructor
public class Gig extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private String title;

    @Column(length = 5000)
    private String description;

    private String thumbnailUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GigStatus status = GigStatus.DRAFT;

    @ElementCollection
    @CollectionTable(name = "gig_tags", joinColumns = @JoinColumn(name = "gig_id"))
    @Column(name = "tag")
    private Set<String> tags = new HashSet<>();

    @Column(precision = 3, scale = 2)
    private BigDecimal avgRating = BigDecimal.ZERO;

    private int reviewCount;

    @OneToMany(mappedBy = "gig", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GigPackage> packages = new ArrayList<>();
}
