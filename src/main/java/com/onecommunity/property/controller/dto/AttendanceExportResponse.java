package com.onecommunity.property.controller.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class AttendanceExportResponse {
    private String fileName;
    private String content;
}
