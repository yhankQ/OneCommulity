package com.onecommunity.property.controller.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

@Data
public class WorkOrderBatchAssignRequest {

    @NotEmpty
    private List<Long> workOrderIds;

    @Valid
    @NotNull
    private AssignRequest assign;
}
