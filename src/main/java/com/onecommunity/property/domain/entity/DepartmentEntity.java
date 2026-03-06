package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_department")
public class DepartmentEntity extends BaseEntity {

    @Column(name = "dept_code", nullable = false, unique = true, length = 64)
    private String deptCode;

    @Column(name = "dept_name", nullable = false, unique = true, length = 64)
    private String deptName;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "sort_no", nullable = false)
    private Integer sortNo = 0;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "ENABLED";

    @Column(name = "remark", length = 256)
    private String remark;

    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;
}
