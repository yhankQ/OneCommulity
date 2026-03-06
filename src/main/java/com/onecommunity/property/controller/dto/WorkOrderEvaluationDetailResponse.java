package com.onecommunity.property.controller.dto;

import java.time.Instant;
import java.util.List;
import lombok.Data;

@Data
public class WorkOrderEvaluationDetailResponse {

    private Long evaluationId;
    private Long workOrderId;
    private Long ownerId;
    private Long staffId;
    private Integer star;
    private String commentText;
    private List<WorkOrderEvalTagResponse> tags;
    private Instant createdAt;
    private boolean edited;
    private Instant editedAt;
    private Integer editCount;
    private boolean canEdit;
    private Long editableSecondsLeft;
}
