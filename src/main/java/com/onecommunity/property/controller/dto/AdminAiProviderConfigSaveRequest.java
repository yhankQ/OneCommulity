package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminAiProviderConfigSaveRequest {

    @NotBlank
    private String providerCode;

    @NotBlank
    @Size(max = 255)
    private String baseUrl;

    @NotBlank
    @Size(max = 128)
    private String modelName;

    @Size(max = 512)
    private String apiKey;

    private Boolean enabled;

    private Boolean active;

    @Size(max = 255)
    private String remark;
}
