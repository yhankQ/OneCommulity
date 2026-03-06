package com.onecommunity.property.controller.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackBatchRequest {

    private List<Long> ids;
    private Long operatorId;
    private Long assigneeId;
    private String assigneeName;
    private String operatorName;
    private String noteText;
    private String summaryText;
}

