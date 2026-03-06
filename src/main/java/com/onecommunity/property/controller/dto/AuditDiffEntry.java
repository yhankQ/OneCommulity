package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditDiffEntry {

    private String path;
    private String changeType;
    private String beforeValue;
    private String afterValue;
}
