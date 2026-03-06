package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackRejectRequest {

    private Long operatorId;
    private String operatorName;
    private String reasonText;
}

