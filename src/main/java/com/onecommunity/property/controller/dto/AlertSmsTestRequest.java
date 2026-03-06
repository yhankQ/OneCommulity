package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AlertSmsTestRequest {

    @NotBlank
    private String mobile;

    private String content;
}
