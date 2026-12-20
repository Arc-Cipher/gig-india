package com.gigindia.app.marketplace.dto;

import com.gigindia.app.marketplace.domain.GigPackage;
import com.gigindia.app.marketplace.domain.PackageTier;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
public class GigPackageResponse {
    private final Long id;
    private final PackageTier tier;
    private final String title;
    private final String description;
    private final BigDecimal priceInr;
    private final int deliveryDays;
    private final int revisions;

    public GigPackageResponse(GigPackage p) {
        this.id = p.getId();
        this.tier = p.getTier();
        this.title = p.getTitle();
        this.description = p.getDescription();
        this.priceInr = p.getPriceInr();
        this.deliveryDays = p.getDeliveryDays();
        this.revisions = p.getRevisions();
    }
}
