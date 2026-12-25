package com.gigindia.app.files.domain;

import com.gigindia.app.common.BaseEntity;
import com.gigindia.app.identity.domain.User;
import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.orders.domain.GigOrder;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "file_assets")
@Getter
@Setter
@NoArgsConstructor
public class FileAsset extends BaseEntity {

    // Exactly one of ownerUser / gig / order is set, depending on category:
    // AVATAR, PORTFOLIO_IMAGE, PORTFOLIO_DOC -> ownerUser
    // GIG_IMAGE                              -> gig
    // DELIVERY_FILE                          -> order
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id")
    private User ownerUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gig_id")
    private Gig gig;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private GigOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FileCategory category;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String contentType;

    private String cloudinaryPublicId;

    private String cloudinaryResourceType;

    @Column(length = 1024)
    private String url;

    @Column(nullable = false)
    private long sizeBytes;
}
