package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CompleteRequest {

    @NotNull
    private Long operatorId;
}
