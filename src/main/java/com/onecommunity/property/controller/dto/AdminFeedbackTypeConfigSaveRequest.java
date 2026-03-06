package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminFeedbackTypeConfigSaveRequest {

    private Long id;
    private String typeCode;
    private String subTypeCode;
    private String subTypeName;
    private Boolean enabled;
    private Integer sortNo;
}
