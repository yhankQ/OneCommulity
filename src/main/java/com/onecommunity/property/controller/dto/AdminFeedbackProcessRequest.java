package com.onecommunity.property.controller.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackProcessRequest {

    private Long operatorId;
    private String operatorName;
    private String contentText;
    private String nextStatus;
    private List<String> attachmentUrls;
}

