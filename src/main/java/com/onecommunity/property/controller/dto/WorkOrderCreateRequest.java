package com.onecommunity.property.controller.dto;

import com.onecommunity.property.domain.model.WorkOrderCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

@Data
public class WorkOrderCreateRequest {

    @NotNull
    private Long ownerId;

    private Long houseId;

    @NotNull
    private WorkOrderCategory category;

    @NotBlank
    @Size(min = 10)
    private String contentText;

    @NotBlank
    private String locationText;

    @NotEmpty
    @Size(max = 6)
    private List<String> imageUrls;

    @Size(max = 6)
    private List<Long> attachmentIds;
}
