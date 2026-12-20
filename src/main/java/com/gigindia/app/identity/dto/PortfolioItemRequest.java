package com.gigindia.app.identity.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PortfolioItemRequest {

    @NotBlank
    private String title;

    private String description;

    private String projectUrl; // the "portfolio link" — image itself goes through /api/files
}
