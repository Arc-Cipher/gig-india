package com.gigindia.app.marketplace.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;

@Getter
@Setter
public class GigCreateRequest {

    @NotBlank
    @Size(max = 120)
    private String title;

    @NotBlank
    private String description;

    @NotNull
    private Long categoryId;

    private String thumbnailUrl;

    private Set<String> tags;

    // Expect exactly one BASIC package; STANDARD/PREMIUM optional for the prototype.
    @NotEmpty
    @Valid
    private List<GigPackageRequest> packages;
}
