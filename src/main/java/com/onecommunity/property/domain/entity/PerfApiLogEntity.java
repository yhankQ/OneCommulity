package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_perf_api_log")
public class PerfApiLogEntity extends BaseEntity {

    @Column(name = "request_path", nullable = false, length = 256)
    private String requestPath;

    @Column(name = "request_method", nullable = false, length = 16)
    private String requestMethod;

    @Column(name = "status_code", nullable = false)
    private int statusCode;

    @Column(name = "success", nullable = false)
    private boolean success = true;

    @Column(name = "duration_ms", nullable = false)
    private long durationMs;

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(name = "trace_id", length = 64)
    private String traceId;

    @Column(name = "error_message", length = 512)
    private String errorMessage;
}
