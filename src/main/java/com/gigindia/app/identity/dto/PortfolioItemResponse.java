package com.gigindia.app.identity.dto;

import com.gigindia.app.identity.domain.PortfolioItem;
import lombok.Getter;

@Getter
public class PortfolioItemResponse {
    private final Long id;
    private final String title;
    private final String description;
    private final String imageUrl;
    private final String projectUrl;

    public PortfolioItemResponse(PortfolioItem item) {
        this.id = item.getId();
        this.title = item.getTitle();
        this.description = item.getDescription();
        this.imageUrl = item.getImageUrl();
        this.projectUrl = item.getProjectUrl();
    }
}
