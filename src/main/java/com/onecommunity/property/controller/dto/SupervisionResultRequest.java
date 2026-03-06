package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SupervisionResultRequest {

    @NotNull
    private Long operatorId;

    @NotBlank
    private String resultText;

    private String status;
}
