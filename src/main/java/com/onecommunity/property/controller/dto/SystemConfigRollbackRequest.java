package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SystemConfigRollbackRequest {

    private String configKey;
    private Long versionNo;
}
