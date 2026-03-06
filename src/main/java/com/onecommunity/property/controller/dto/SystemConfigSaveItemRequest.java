package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SystemConfigSaveItemRequest {

    private String configKey;
    private String configGroup;
    private String valueType;
    private String valueJson;
    private Boolean enabled;
    private String remark;
}
