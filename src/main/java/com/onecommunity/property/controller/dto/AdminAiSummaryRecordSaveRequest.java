package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminAiSummaryRecordSaveRequest {

    @NotBlank
    @Size(max = 64)
    private String moduleCode;

    @NotBlank
    @Size(max = 128)
    private String moduleName;

    @Size(max = 32)
    private String providerCode;

    @Size(max = 128)
    private String modelName;

    @Size(max = 20000)
    private String prompt;

    @NotBlank
    @Size(max = 20000)
    private String content;

    @Size(max = 20000)
    private String filtersJson;
}
