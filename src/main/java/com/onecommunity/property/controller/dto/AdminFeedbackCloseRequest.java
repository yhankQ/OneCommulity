package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackCloseRequest {

    private Long operatorId;
    private String operatorName;
    private String summaryText;
}

