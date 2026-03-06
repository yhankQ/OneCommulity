package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DepartmentResponse {

    private Long id;
    private String deptCode;
    private String deptName;
    private Long parentId;
    private Integer sortNo;
    private String status;
    private String remark;
    private Instant createdAt;
    private Instant updatedAt;
}
