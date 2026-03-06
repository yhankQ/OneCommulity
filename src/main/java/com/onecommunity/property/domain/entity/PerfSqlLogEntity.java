package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_perf_sql_log")
public class PerfSqlLogEntity extends BaseEntity {

    @Column(name = "data_source_name", length = 64)
    private String dataSourceName;

    @Column(name = "sql_template", columnDefinition = "LONGTEXT")
    private String sqlTemplate;

    @Column(name = "sql_type", length = 16)
    private String sqlType;

    @Column(name = "elapsed_ms", nullable = false)
    private long elapsedMs;

    @Column(name = "success", nullable = false)
    private boolean success = true;

    @Column(name = "trace_id", length = 64)
    private String traceId;

    @Column(name = "request_path", length = 256)
    private String requestPath;

    @Column(name = "error_message", length = 512)
    private String errorMessage;
}
