package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

@Data
public class ProcessLogCreateRequest {

    @NotNull
    private Long operatorId;

    @NotBlank
    private String contentText;

    private List<String> mediaUrls;
}
