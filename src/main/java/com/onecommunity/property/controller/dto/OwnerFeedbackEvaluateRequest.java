package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerFeedbackEvaluateRequest {

    private Long ownerId;
    private Integer star;
    private String evaluateText;
}

