package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WorkOrderEvalTagUpsertRequest {

    @NotBlank
    private String tagCode;

    @NotBlank
    private String tagName;

    @NotBlank
    private String sentiment;

    @NotNull
    private Integer sortNo;

    private Boolean enabled;
}
