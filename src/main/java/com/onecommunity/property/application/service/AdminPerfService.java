package com.onecommunity.property.application.service;

import com.onecommunity.property.domain.entity.PerfApiLogEntity;
import com.onecommunity.property.domain.entity.PerfMinuteAggEntity;
import com.onecommunity.property.domain.entity.PerfSqlLogEntity;
import com.onecommunity.property.repository.PerfApiLogRepository;
import com.onecommunity.property.repository.PerfMinuteAggRepository;
import com.onecommunity.property.repository.PerfSqlLogRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminPerfService {

    private static final DateTimeFormatter BUCKET_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String METRIC_TYPE_API = "API";
    private static final String METRIC_TYPE_SQL = "SQL";

    private final PerfApiLogRepository perfApiLogRepository;
    private final PerfSqlLogRepository perfSqlLogRepository;
    private final PerfMinuteAggRepository perfMinuteAggRepository;
    private final SystemConfigService systemConfigService;

    public AdminPerfService(
        PerfApiLogRepository perfApiLogRepository,
        PerfSqlLogRepository perfSqlLogRepository,
        PerfMinuteAggRepository perfMinuteAggRepository,
        SystemConfigService systemConfigService
    ) {
        this.perfApiLogRepository = perfApiLogRepository;
        this.perfSqlLogRepository = perfSqlLogRepository;
        this.perfMinuteAggRepository = perfMinuteAggRepository;
        this.systemConfigService = systemConfigService;
    }

    @Transactional
    public void recordApi(
        String requestPath,
        String requestMethod,
        int statusCode,
        long durationMs,
        Long operatorId,
        String traceId,
        String errorMessage
    ) {
        if (!isAdminPath(requestPath)) {
            return;
        }
        PerfApiLogEntity row = new PerfApiLogEntity();
        row.setRequestPath(trimToLen(requestPath, 256));
        row.setRequestMethod(trimToLen(defaultIfBlank(requestMethod, "GET"), 16));
        row.setStatusCode(statusCode);
        row.setSuccess(statusCode < 400);
        row.setDurationMs(Math.max(durationMs, 0L));
        row.setOperatorId(operatorId);
        row.setTraceId(trimToLen(traceId, 64));
        row.setErrorMessage(trimToLen(errorMessage, 512));
        row.setCreatedAt(Instant.now());
        row.setUpdatedAt(Instant.now());
        perfApiLogRepository.save(row);

        long slowThreshold = systemConfigService.getLong("admin.perf.api_slow_threshold_ms", 800L);
        updateMinuteAgg(
            truncateToMinute(Instant.now()),
            METRIC_TYPE_API,
            row.getRequestMethod() + " " + row.getRequestPath(),
            row.getDurationMs(),
            row.isSuccess(),
            row.getDurationMs() >= slowThreshold
        );
    }

    @Transactional
    public void recordSql(
        String sqlTemplate,
        String sqlType,
        long elapsedMs,
        boolean success,
        String traceId,
        String requestPath,
        String errorMessage
    ) {
        if (!isAdminPath(requestPath)) {
            return;
        }
        long cost = Math.max(elapsedMs, 0L);
        long slowThreshold = systemConfigService.getLong("admin.perf.sql_slow_threshold_ms", 300L);
        boolean slow = cost >= slowThreshold;
        if (!slow && success) {
            return;
        }

        PerfSqlLogEntity row = new PerfSqlLogEntity();
        row.setDataSourceName("default");
        row.setSqlTemplate(trimToLen(defaultIfBlank(sqlTemplate, "unknown"), 4000));
        row.setSqlType(trimToLen(defaultIfBlank(sqlType, "UNKNOWN"), 16));
        row.setElapsedMs(cost);
        row.setSuccess(success);
        row.setTraceId(trimToLen(traceId, 64));
        row.setRequestPath(trimToLen(requestPath, 256));
        row.setErrorMessage(trimToLen(errorMessage, 512));
        row.setCreatedAt(Instant.now());
        row.setUpdatedAt(Instant.now());
        perfSqlLogRepository.save(row);

        updateMinuteAgg(
            truncateToMinute(Instant.now()),
            METRIC_TYPE_SQL,
            trimToLen(row.getSqlType() + " " + row.getSqlTemplate(), 128),
            row.getElapsedMs(),
            row.isSuccess(),
            slow
        );
    }

    public Map<String, Object> overview(int hours) {
        int safeHours = Math.min(Math.max(hours, 1), 24 * 30);
        Instant from = Instant.now().minus(safeHours, ChronoUnit.HOURS);
        long totalApi = perfApiLogRepository.countByCreatedAtAfter(from);
        long failApi = perfApiLogRepository.countByCreatedAtAfterAndSuccessFalse(from);
        long slowApiThreshold = systemConfigService.getLong("admin.perf.api_slow_threshold_ms", 800L);
        long slowSqlThreshold = systemConfigService.getLong("admin.perf.sql_slow_threshold_ms", 300L);

        List<Object[]> apiAgg = perfApiLogRepository.aggregateApiByPath(from);
        double avgApiCost = 0d;
        if (!apiAgg.isEmpty()) {
            double totalWeighted = 0d;
            long totalCount = 0;
            for (Object[] row : apiAgg) {
                long count = parseLong(row[2]);
                double avg = parseDouble(row[3]);
                totalWeighted += avg * count;
                totalCount += count;
            }
            if (totalCount > 0) {
                avgApiCost = totalWeighted / totalCount;
            }
        }

        long slowApiCount = perfApiLogRepository.findSlowApis(from, slowApiThreshold).size();
        long slowSqlCount = perfSqlLogRepository.findSlowSql(from, slowSqlThreshold).size();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("from", from);
        data.put("to", Instant.now());
        data.put("totalApiCount", totalApi);
        data.put("failApiCount", failApi);
        data.put("failRate", totalApi == 0 ? 0d : round((double) failApi * 100d / (double) totalApi, 2));
        data.put("avgApiCostMs", round(avgApiCost, 2));
        data.put("slowApiCount", slowApiCount);
        data.put("slowSqlCount", slowSqlCount);
        data.put("apiSlowThresholdMs", slowApiThreshold);
        data.put("sqlSlowThresholdMs", slowSqlThreshold);
        return data;
    }

    public List<Map<String, Object>> trends(int minutes) {
        int safeMinutes = Math.min(Math.max(minutes, 10), 24 * 60);
        Instant from = Instant.now().minus(safeMinutes, ChronoUnit.MINUTES);
        List<PerfApiLogEntity> logs = perfApiLogRepository.findByCreatedAtAfterOrderByCreatedAtAsc(from);
        Map<String, MutableTrend> buckets = new LinkedHashMap<>();
        for (PerfApiLogEntity row : logs) {
            String key = formatMinuteBucket(row.getCreatedAt());
            MutableTrend bucket = buckets.computeIfAbsent(key, k -> new MutableTrend());
            bucket.total += 1;
            if (!row.isSuccess()) {
                bucket.failed += 1;
            }
            bucket.totalCost += row.getDurationMs();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, MutableTrend> entry : buckets.entrySet()) {
            MutableTrend value = entry.getValue();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("bucket", entry.getKey());
            row.put("totalCount", value.total);
            row.put("failCount", value.failed);
            row.put("failRate", value.total == 0 ? 0d : round((double) value.failed * 100d / value.total, 2));
            row.put("avgCostMs", value.total == 0 ? 0d : round((double) value.totalCost / value.total, 2));
            result.add(row);
        }
        return result;
    }

    public List<Map<String, Object>> slowApis(int hours, int limit) {
        int safeHours = Math.min(Math.max(hours, 1), 24 * 30);
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        long threshold = systemConfigService.getLong("admin.perf.api_slow_threshold_ms", 800L);
        Instant from = Instant.now().minus(safeHours, ChronoUnit.HOURS);
        return perfApiLogRepository.findSlowApis(from, threshold).stream()
            .limit(safeLimit)
            .map(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", item.getId());
                row.put("requestPath", item.getRequestPath());
                row.put("requestMethod", item.getRequestMethod());
                row.put("statusCode", item.getStatusCode());
                row.put("success", item.isSuccess());
                row.put("durationMs", item.getDurationMs());
                row.put("operatorId", item.getOperatorId());
                row.put("traceId", item.getTraceId());
                row.put("errorMessage", item.getErrorMessage());
                row.put("createdAt", item.getCreatedAt());
                return row;
            }).toList();
    }

    public List<Map<String, Object>> slowSql(int hours, int limit) {
        int safeHours = Math.min(Math.max(hours, 1), 24 * 30);
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        long threshold = systemConfigService.getLong("admin.perf.sql_slow_threshold_ms", 300L);
        Instant from = Instant.now().minus(safeHours, ChronoUnit.HOURS);
        return perfSqlLogRepository.findSlowSql(from, threshold).stream()
            .limit(safeLimit)
            .map(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", item.getId());
                row.put("sqlTemplate", item.getSqlTemplate());
                row.put("sqlType", item.getSqlType());
                row.put("elapsedMs", item.getElapsedMs());
                row.put("success", item.isSuccess());
                row.put("traceId", item.getTraceId());
                row.put("requestPath", item.getRequestPath());
                row.put("errorMessage", item.getErrorMessage());
                row.put("createdAt", item.getCreatedAt());
                return row;
            }).toList();
    }

    @Transactional
    protected void updateMinuteAgg(
        Instant metricMinute,
        String metricType,
        String metricKey,
        long costMs,
        boolean success,
        boolean slow
    ) {
        PerfMinuteAggEntity agg = perfMinuteAggRepository
            .findByMetricMinuteAndMetricTypeAndMetricKey(metricMinute, metricType, metricKey)
            .orElseGet(PerfMinuteAggEntity::new);
        if (agg.getId() == null) {
            agg.setMetricMinute(metricMinute);
            agg.setMetricType(metricType);
            agg.setMetricKey(metricKey);
            agg.setTotalCount(0L);
            agg.setFailCount(0L);
            agg.setSlowCount(0L);
            agg.setAvgCostMs(BigDecimal.ZERO);
            agg.setMaxCostMs(0L);
        }
        long totalBefore = agg.getTotalCount();
        agg.setTotalCount(totalBefore + 1);
        if (!success) {
            agg.setFailCount(agg.getFailCount() + 1);
        }
        if (slow) {
            agg.setSlowCount(agg.getSlowCount() + 1);
        }
        long oldMax = agg.getMaxCostMs();
        agg.setMaxCostMs(Math.max(oldMax, costMs));
        BigDecimal oldAvg = agg.getAvgCostMs() == null ? BigDecimal.ZERO : agg.getAvgCostMs();
        BigDecimal totalCostBefore = oldAvg.multiply(BigDecimal.valueOf(Math.max(totalBefore, 0L)));
        BigDecimal totalCostNow = totalCostBefore.add(BigDecimal.valueOf(costMs));
        BigDecimal avgNow = agg.getTotalCount() <= 0
            ? BigDecimal.ZERO
            : totalCostNow.divide(BigDecimal.valueOf(agg.getTotalCount()), 2, RoundingMode.HALF_UP);
        agg.setAvgCostMs(avgNow);
        agg.setUpdatedAt(Instant.now());
        if (agg.getCreatedAt() == null) {
            agg.setCreatedAt(Instant.now());
        }
        perfMinuteAggRepository.save(agg);
    }

    private boolean isAdminPath(String requestPath) {
        return requestPath != null && requestPath.startsWith("/api/admin/");
    }

    private Instant truncateToMinute(Instant time) {
        return LocalDateTime.ofInstant(time, ZoneId.systemDefault())
            .withSecond(0)
            .withNano(0)
            .atZone(ZoneId.systemDefault())
            .toInstant();
    }

    private String formatMinuteBucket(Instant time) {
        return BUCKET_FMT.format(LocalDateTime.ofInstant(time, ZoneId.systemDefault()));
    }

    private static String trimToLen(String value, int maxLen) {
        if (value == null) return null;
        String text = value.trim();
        if (text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen);
    }

    private static String defaultIfBlank(String value, String defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value.trim();
    }

    private static double parseDouble(Object value) {
        if (value == null) return 0d;
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ex) {
            return 0d;
        }
    }

    private static long parseLong(Object value) {
        if (value == null) return 0L;
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ex) {
            return 0L;
        }
    }

    private static double round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class MutableTrend {
        private long total;
        private long failed;
        private long totalCost;
    }
}
