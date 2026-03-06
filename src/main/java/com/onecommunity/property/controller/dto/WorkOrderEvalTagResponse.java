package com.onecommunity.property.controller.dto;

import lombok.Data;

@Data
public class WorkOrderEvalTagResponse {

    private Long id;
    private String tagCode;
    private String tagName;
    private String sentiment;
    private boolean enabled;
    private Integer sortNo;
}
