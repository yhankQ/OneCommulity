package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignRequest {
    @NotNull
    private Long adminId;

    @NotNull
    private Long staffId;

    private String remark;
}
