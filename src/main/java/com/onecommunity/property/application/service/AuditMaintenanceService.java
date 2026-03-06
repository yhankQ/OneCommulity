package com.onecommunity.property.application.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class AuditMaintenanceService {

    private final JdbcTemplate jdbcTemplate;

    public AuditMaintenanceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    @Scheduled(cron = "0 30 2 * * ?")
    public void archiveOldAuditEvents() {
        Instant threshold = Instant.now().minus(90, ChronoUnit.DAYS);
        int inserted = jdbcTemplate.update("""
            INSERT INTO audit_event_archive (
              id, trace_id, module, event_type, action, actor_id, actor_name, actor_role, target_type, target_id,
              target_name, result, risk_level, ip_address, user_agent, request_path, request_method, error_code,
              error_message, before_json, after_json, extra_json, integrity_hash, created_at, updated_at
            )
            SELECT
              id, trace_id, module, event_type, action, actor_id, actor_name, actor_role, target_type, target_id,
              target_name, result, risk_level, ip_address, user_agent, request_path, request_method, error_code,
              error_message, before_json, after_json, extra_json, integrity_hash, created_at, updated_at
            FROM audit_event
            WHERE created_at < ?
              AND id NOT IN (SELECT id FROM audit_event_archive)
            """, threshold);

        int deleted = jdbcTemplate.update("DELETE FROM audit_event WHERE created_at < ?", threshold);
        if (inserted > 0 || deleted > 0) {
            log.info("audit archive job done, inserted={}, deleted={}, threshold={}", inserted, deleted, threshold);
        }
    }
}
