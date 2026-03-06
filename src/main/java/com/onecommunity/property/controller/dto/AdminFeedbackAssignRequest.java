package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackAssignRequest {

    private Long operatorId;
    private Long assigneeId;
    private String assigneeName;
    private String noteText;
}

