package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerFeedbackCommentRequest {

    private Long ownerId;
    private String contentText;
}

