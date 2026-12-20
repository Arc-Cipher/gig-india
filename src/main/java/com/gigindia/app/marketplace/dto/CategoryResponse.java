package com.gigindia.app.marketplace.dto;

import com.gigindia.app.marketplace.domain.Category;
import lombok.Getter;

@Getter
public class CategoryResponse {
    private final Long id;
    private final String name;
    private final String slug;
    private final Long parentId;

    public CategoryResponse(Category category) {
        this.id = category.getId();
        this.name = category.getName();
        this.slug = category.getSlug();
        this.parentId = category.getParent() != null ? category.getParent().getId() : null;
    }
}
