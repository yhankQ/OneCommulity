package com.onecommunity.property.controller.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerFeedbackCreateRequest {

    private Long ownerId;
    private String typeCode;
    private String subTypeCode;
    private String title;
    private String contentText;
    private String locationText;
    private Boolean anonymousFlag;
    private Boolean confidentialFlag;
    private List<String> mediaUrls;
    private String expectedTimeCode;
    private String urgencyCode;
}

