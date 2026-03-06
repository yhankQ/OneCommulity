package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "evidence_export")
public class EvidenceExportEntity extends BaseEntity {

    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId;

    @Column(name = "operator_id", nullable = false)
    private Long operatorId;

    @Column(name = "export_scope", nullable = false, length = 32)
    private String exportScope;

    @Column(name = "file_url", nullable = false, length = 256)
    private String fileUrl;

    @Column(name = "export_status", nullable = false, length = 16)
    private String exportStatus = "SUCCESS";

    @Column(name = "error_message", length = 512)
    private String errorMessage;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "finished_at")
    private Instant finishedAt;
}
