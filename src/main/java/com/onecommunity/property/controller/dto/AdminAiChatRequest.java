package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminAiChatRequest {

    private String providerCode;

    @NotBlank
    @Size(max = 8000)
    private String prompt;

    @DecimalMin("0.0")
    @DecimalMax("2.0")
    private Double temperature;

    private Integer maxTokens;
}
