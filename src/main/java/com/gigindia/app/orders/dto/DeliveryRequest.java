package com.gigindia.app.orders.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeliveryRequest {

    @NotBlank
    private String message;

    private String fileUrl;
}
