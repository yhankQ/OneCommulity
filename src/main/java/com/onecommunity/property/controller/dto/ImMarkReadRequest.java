package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ImMarkReadRequest {

    @NotNull
    private Long userId;
}
