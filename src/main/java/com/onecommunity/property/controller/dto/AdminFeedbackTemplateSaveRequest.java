package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackTemplateSaveRequest {

    private Long id;
    private String templateName;
    private String templateText;
    private Boolean enabled;
    private Integer sortNo;
}
