package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

@Data
public class EvaluateRequest {

    @NotNull
    private Long ownerId;

    @NotNull
    @Min(1)
    @Max(5)
    private Integer star;

    private String commentText;

    private List<Long> tagIds;
}
