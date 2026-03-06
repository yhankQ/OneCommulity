package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealRequest {

    @NotNull
    private Long ownerId;

    @NotBlank
    private String reason;
}
