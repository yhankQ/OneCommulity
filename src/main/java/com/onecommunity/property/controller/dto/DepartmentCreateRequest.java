package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DepartmentCreateRequest {

    @NotBlank
    private String deptCode;

    @NotBlank
    private String deptName;

    private Long parentId;

    private Integer sortNo;

    private String status;

    private String remark;
}
