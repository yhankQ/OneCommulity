package com.onecommunity.property.controller.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackReplyRequest {

    private Long operatorId;
    private String operatorName;
    private String contentText;
    private Boolean privateReply;
    private List<String> attachmentUrls;
}

