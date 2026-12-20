package com.gigindia.app.orders.domain;

import com.gigindia.app.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "revision_requests")
@Getter
@Setter
@NoArgsConstructor
public class RevisionRequest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private GigOrder order;

    @Column(nullable = false, length = 2000)
    private String message;
}
