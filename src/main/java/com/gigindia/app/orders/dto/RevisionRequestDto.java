package com.gigindia.app.orders.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RevisionRequestDto {

    @NotBlank
    private String message;
}
