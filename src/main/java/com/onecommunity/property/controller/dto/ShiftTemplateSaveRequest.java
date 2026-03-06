package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShiftTemplateSaveRequest {
    private Long id;
    private String templateName;
    private String descriptionText;
    private String contentJson;
    private Boolean enabled;
}
