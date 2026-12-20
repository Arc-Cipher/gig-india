package com.gigindia.app.marketplace.dto;

import com.gigindia.app.marketplace.domain.PackageTier;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class GigPackageRequest {

    @NotNull
    private PackageTier tier;

    @NotBlank
    private String title;

    private String description;

    @NotNull
    @DecimalMin(value = "1.00", message = "Price must be at least ₹1")
    private BigDecimal priceInr;

    @Min(1)
    private int deliveryDays;

    @Min(0)
    private int revisions;
}
