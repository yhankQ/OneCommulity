package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerAiImageSummaryRequest {

    @NotEmpty
    @Size(max = 6)
    private List<@Size(max = 4_000_000) String> imageDataUrls;

    @Size(max = 32)
    private String category;

    @Size(max = 120)
    private String locationText;

    @Size(max = 500)
    private String userHint;
}
