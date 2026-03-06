package com.onecommunity.property.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.application.service.audit.LoginEventWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AuditDiffEntry;
import com.onecommunity.property.controller.dto.AuditEventQueryRequest;
import com.onecommunity.property.controller.dto.AuditEventResponse;
import com.onecommunity.property.controller.dto.AuditLoginEventQueryRequest;
import com.onecommunity.property.controller.dto.AuditLoginEventResponse;
import com.onecommunity.property.controller.dto.AuditReplayNode;
import com.onecommunity.property.controller.dto.AuditSummaryResponse;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.AuditEventEntity;
import com.onecommunity.property.domain.entity.AuthLoginEventEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.repository.AuditEventRepository;
import com.onecommunity.property.repository.AuthLoginEventRepository;
import com.onecommunity.property.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final AuthLoginEventRepository authLoginEventRepository;
    private final AuditContextResolver auditContextResolver;
    private final AuditRiskService auditRiskService;
    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;

    public AuditService(
        AuditEventRepository auditEventRepository,
        AuthLoginEventRepository authLoginEventRepository,
        AuditContextResolver auditContextResolver,
        AuditRiskService auditRiskService,
        ObjectMapper objectMapper,
        UserRepository userRepository
    ) {
        this.auditEventRepository = auditEventRepository;
        this.authLoginEventRepository = authLoginEventRepository;
        this.auditContextResolver = auditContextResolver;
        this.auditRiskService = auditRiskService;
        this.objectMapper = objectMapper;
        this.userRepository = userRepository;
    }

    @Transactional
    public AuditEventEntity record(AuditWriteRequest request) {
        AuditEventEntity entity = new AuditEventEntity();
        entity.setTraceId(auditContextResolver.traceId());
        entity.setModule(safeUpper(request.getModule()));
        entity.setEventType(safeUpper(request.getEventType()));
        entity.setAction(safeUpper(request.getAction()));
        entity.setActorId(request.getActorId());
        entity.setActorName(request.getActorName());
        entity.setActorRole(request.getActorRole());
        entity.setTargetType(safeUpper(request.getTargetType()));
        entity.setTargetId(request.getTargetId());
        entity.setTargetName(request.getTargetName());
        entity.setResult(safeUpper(defaultIfBlank(request.getResult(), "SUCCESS")));
        entity.setRiskLevel(safeUpper(defaultIfBlank(request.getRiskLevel(), "LOW")));
        entity.setIpAddress(auditContextResolver.ipAddress());
        entity.setUserAgent(auditContextResolver.userAgent());
        entity.setRequestPath(auditContextResolver.requestPath());
        entity.setRequestMethod(auditContextResolver.requestMethod());
        entity.setErrorCode(request.getErrorCode());
        entity.setErrorMessage(request.getErrorMessage());
        entity.setBeforeJson(request.getBeforeJson());
        entity.setAfterJson(request.getAfterJson());
        entity.setExtraJson(request.getExtraJson());
        entity.setIntegrityHash(buildIntegrityHash(entity));
        AuditEventEntity saved = auditEventRepository.save(entity);

        int impactCount = extractImpactCount(request.getExtraJson());
        auditRiskService.evaluateForAuditEvent(saved, impactCount);
        return saved;
    }

    @Transactional
    public AuthLoginEventEntity recordLoginEvent(LoginEventWriteRequest request) {
        AuthLoginEventEntity entity = new AuthLoginEventEntity();
        entity.setTraceId(auditContextResolver.traceId());
        entity.setUserId(request.getUserId());
        entity.setMobile(request.getMobile());
        entity.setLoginType(safeUpper(request.getLoginType()));
        entity.setResult(safeUpper(request.getResult()));
        entity.setFailureReason(request.getFailureReason());
        entity.setIpAddress(auditContextResolver.ipAddress());
        entity.setUserAgent(auditContextResolver.userAgent());
        entity.setDeviceFingerprint(request.getDeviceFingerprint());
        entity.setGeoCity(request.getGeoCity());
        AuthLoginEventEntity saved = authLoginEventRepository.save(entity);

        if ("FAIL".equalsIgnoreCase(saved.getResult()) && !isBlank(saved.getMobile())) {
            long failedCount = authLoginEventRepository.countByMobileAndResultAndCreatedAtAfter(saved.getMobile(), "FAIL",
                Instant.now().minus(15, ChronoUnit.MINUTES));
            if (failedCount >= 5) {
                auditRiskService.createAlert("AUTH_BRUTE_FORCE", "HIGH", null, "15分钟内登录失败超过5次");
            }
        }
        if (!isBlank(saved.getResult()) && saved.getUserId() != null) {
            List<AuthLoginEventEntity> latest = authLoginEventRepository
                .findByUserIdAndResultAndCreatedAtAfterOrderByCreatedAtDesc(
                    saved.getUserId(), "SUCCESS", Instant.now().minus(24, ChronoUnit.HOURS));
            if (latest.stream().map(AuthLoginEventEntity::getIpAddress).filter(v -> !isBlank(v)).distinct().count() >= 2) {
                auditRiskService.createAlert("AUTH_SUSPICIOUS_IP", "MEDIUM", null, "24小时内出现多个来源IP");
            }
        }
        return saved;
    }

    public PagedResponse<AuditEventResponse> listEvents(AuditEventQueryRequest request, boolean sensitive) {
        Instant from = request.getFrom() == null ? Instant.now().minus(30, ChronoUnit.DAYS) : request.getFrom();
        Instant to = request.getTo() == null ? Instant.now() : request.getTo();
        int page = Math.max(request.getPage(), 0);
        int size = Math.max(1, Math.min(request.getSize(), 200));

        Page<AuditEventEntity> result = auditEventRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            appendEq(predicates, cb, root.get("module"), request.getModule());
            appendEq(predicates, cb, root.get("eventType"), request.getEventType());
            appendEq(predicates, cb, root.get("action"), request.getAction());
            appendEq(predicates, cb, root.get("result"), request.getResult());
            appendEq(predicates, cb, root.get("riskLevel"), request.getRiskLevel());
            if (request.getActorId() != null) {
                predicates.add(cb.equal(root.get("actorId"), request.getActorId()));
            }
            appendEq(predicates, cb, root.get("targetType"), request.getTargetType());
            if (request.getTargetId() != null) {
                predicates.add(cb.equal(root.get("targetId"), request.getTargetId()));
            }
            if (!isBlank(request.getTraceId())) {
                predicates.add(cb.equal(root.get("traceId"), request.getTraceId().trim()));
            }
            if (!isBlank(request.getKeyword())) {
                String keyword = "%" + request.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("targetName")), keyword),
                    cb.like(cb.lower(root.get("errorMessage")), keyword),
                    cb.like(cb.lower(root.get("actorName")), keyword),
                    cb.like(cb.lower(root.get("eventType")), keyword)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        }, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        Map<Long, String> actorNameMap = loadActorNameMap(result.getContent());
        List<AuditEventResponse> rows = result.getContent().stream()
            .map(item -> toEventResponse(item, sensitive, actorNameMap))
            .toList();
        return PagedResponse.of(rows, page, size, result.getTotalElements());
    }

    public AuditEventResponse detail(Long id, boolean sensitive) {
        AuditEventEntity entity = auditEventRepository.findById(id)
            .orElseThrow(() -> new BizException("AUDIT_EVENT_NOT_FOUND", "审计事件不存在"));
        return toEventResponse(entity, sensitive, loadActorNameMap(List.of(entity)));
    }

    public PagedResponse<AuditLoginEventResponse> listLoginEvents(AuditLoginEventQueryRequest request, boolean sensitive) {
        Instant from = request.getFrom() == null ? Instant.now().minus(30, ChronoUnit.DAYS) : request.getFrom();
        Instant to = request.getTo() == null ? Instant.now() : request.getTo();
        int page = Math.max(request.getPage(), 0);
        int size = Math.max(1, Math.min(request.getSize(), 200));

        Page<AuthLoginEventEntity> result = authLoginEventRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            if (request.getUserId() != null) {
                predicates.add(cb.equal(root.get("userId"), request.getUserId()));
            }
            appendEq(predicates, cb, root.get("mobile"), request.getMobile());
            appendEq(predicates, cb, root.get("loginType"), request.getLoginType());
            appendEq(predicates, cb, root.get("result"), request.getResult());
            appendEq(predicates, cb, root.get("ipAddress"), request.getIpAddress());
            return cb.and(predicates.toArray(new Predicate[0]));
        }, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<AuditLoginEventResponse> rows = result.getContent().stream().map(item -> toLoginResponse(item, sensitive)).toList();
        return PagedResponse.of(rows, page, size, result.getTotalElements());
    }

    public AuditSummaryResponse summary(Instant from, Instant to) {
        Instant fromTime = from == null ? Instant.now().minus(30, ChronoUnit.DAYS) : from;
        Instant toTime = to == null ? Instant.now() : to;
        Instant todayStart = Instant.now().truncatedTo(ChronoUnit.DAYS);

        AuditSummaryResponse response = new AuditSummaryResponse();
        response.setTotalEvents(auditEventRepository.countByCreatedAtBetween(fromTime, toTime));
        response.setFailedLoginCount(authLoginEventRepository.countByResultAndCreatedAtBetween("FAIL", fromTime, toTime));
        response.setHighRiskCount(auditEventRepository.countByRiskLevelInAndCreatedAtBetween(List.of("HIGH", "CRITICAL"),
            fromTime, toTime));
        response.setTodayHighRiskCount(auditEventRepository.countByRiskLevelInAndCreatedAtBetween(List.of("HIGH", "CRITICAL"),
            todayStart, Instant.now()));
        return response;
    }

    public List<AuditReplayNode> replay(
        Instant from,
        Instant to,
        Long actorId,
        String actorRole,
        String module,
        String riskLevel,
        String traceId
    ) {
        Instant fromTime = from == null ? Instant.now().minus(7, ChronoUnit.DAYS) : from;
        Instant toTime = to == null ? Instant.now() : to;
        List<AuditEventEntity> rows = auditEventRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromTime));
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toTime));
            if (actorId != null) {
                predicates.add(cb.equal(root.get("actorId"), actorId));
            }
            appendEq(predicates, cb, root.get("actorRole"), actorRole);
            appendEq(predicates, cb, root.get("module"), module);
            appendEq(predicates, cb, root.get("riskLevel"), riskLevel);
            if (!isBlank(traceId)) {
                predicates.add(cb.equal(root.get("traceId"), traceId.trim()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        }, Sort.by(Sort.Direction.ASC, "createdAt"));

        Map<Long, String> actorNameMap = loadActorNameMap(rows);
        return rows.stream().map(item -> toReplayNode(item, actorNameMap)).toList();
    }

    public List<AuditDiffEntry> diff(Long eventId) {
        AuditEventEntity entity = auditEventRepository.findById(eventId)
            .orElseThrow(() -> new BizException("AUDIT_EVENT_NOT_FOUND", "审计事件不存在"));
        return diffByJson(entity.getBeforeJson(), entity.getAfterJson());
    }

    public List<AuditDiffEntry> diffByJson(String beforeJson, String afterJson) {
        List<AuditDiffEntry> entries = new ArrayList<>();
        JsonNode beforeNode = parseJson(beforeJson);
        JsonNode afterNode = parseJson(afterJson);
        compareJson("$", beforeNode, afterNode, entries);
        return entries;
    }

    private AuditEventResponse toEventResponse(AuditEventEntity entity, boolean sensitive, Map<Long, String> actorNameMap) {
        AuditEventResponse response = new AuditEventResponse();
        response.setId(entity.getId());
        response.setTraceId(entity.getTraceId());
        response.setModule(entity.getModule());
        response.setEventType(entity.getEventType());
        response.setAction(entity.getAction());
        response.setActorId(entity.getActorId());
        response.setActorName(resolveActorName(entity.getActorId(), entity.getActorName(), actorNameMap));
        response.setActorRole(entity.getActorRole());
        response.setTargetType(entity.getTargetType());
        response.setTargetId(entity.getTargetId());
        response.setTargetName(entity.getTargetName());
        response.setResult(entity.getResult());
        response.setRiskLevel(entity.getRiskLevel());
        response.setIpAddress(maskIp(entity.getIpAddress(), sensitive));
        response.setUserAgent(entity.getUserAgent());
        response.setRequestPath(entity.getRequestPath());
        response.setRequestMethod(entity.getRequestMethod());
        response.setErrorCode(entity.getErrorCode());
        response.setErrorMessage(entity.getErrorMessage());
        response.setBeforeJson(entity.getBeforeJson());
        response.setAfterJson(entity.getAfterJson());
        response.setExtraJson(entity.getExtraJson());
        response.setIntegrityHash(entity.getIntegrityHash());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private AuditReplayNode toReplayNode(AuditEventEntity entity, Map<Long, String> actorNameMap) {
        AuditReplayNode node = new AuditReplayNode();
        node.setId(entity.getId());
        node.setTraceId(entity.getTraceId());
        node.setModule(entity.getModule());
        node.setEventType(entity.getEventType());
        node.setAction(entity.getAction());
        node.setActorId(entity.getActorId());
        node.setActorName(resolveActorName(entity.getActorId(), entity.getActorName(), actorNameMap));
        node.setActorRole(entity.getActorRole());
        node.setTargetType(entity.getTargetType());
        node.setTargetId(entity.getTargetId());
        node.setTargetName(entity.getTargetName());
        node.setResult(entity.getResult());
        node.setRiskLevel(entity.getRiskLevel());
        node.setRequestPath(entity.getRequestPath());
        node.setRequestMethod(entity.getRequestMethod());
        node.setCreatedAt(entity.getCreatedAt());
        return node;
    }

    private AuditLoginEventResponse toLoginResponse(AuthLoginEventEntity entity, boolean sensitive) {
        AuditLoginEventResponse response = new AuditLoginEventResponse();
        response.setId(entity.getId());
        response.setTraceId(entity.getTraceId());
        response.setUserId(entity.getUserId());
        response.setMobile(maskMobile(entity.getMobile(), sensitive));
        response.setLoginType(entity.getLoginType());
        response.setResult(entity.getResult());
        response.setFailureReason(entity.getFailureReason());
        response.setIpAddress(maskIp(entity.getIpAddress(), sensitive));
        response.setUserAgent(entity.getUserAgent());
        response.setDeviceFingerprint(entity.getDeviceFingerprint());
        response.setGeoCity(entity.getGeoCity());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private void appendEq(List<Predicate> predicates, jakarta.persistence.criteria.CriteriaBuilder cb,
        jakarta.persistence.criteria.Path<String> field, String value) {
        if (!isBlank(value)) {
            predicates.add(cb.equal(field, value.trim().toUpperCase()));
        }
    }

    private String buildIntegrityHash(AuditEventEntity entity) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String payload = String.join("|",
                safe(entity.getTraceId()),
                safe(entity.getModule()),
                safe(entity.getEventType()),
                safe(entity.getAction()),
                safe(entity.getResult()),
                safe(entity.getRiskLevel()),
                safe(entity.getTargetType()),
                safe(entity.getTargetName()),
                safe(entity.getErrorCode()),
                safe(entity.getErrorMessage())
            );
            return HexFormat.of().formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            return null;
        }
    }

    private int extractImpactCount(String extraJson) {
        if (isBlank(extraJson)) {
            return 0;
        }
        String lower = extraJson.toLowerCase();
        int idx = lower.indexOf("\"impactcount\":");
        if (idx < 0) {
            return 0;
        }
        int start = idx + "\"impactcount\":".length();
        int end = start;
        while (end < lower.length() && Character.isDigit(lower.charAt(end))) {
            end++;
        }
        try {
            return Integer.parseInt(lower.substring(start, end));
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String maskMobile(String value, boolean sensitive) {
        if (sensitive || isBlank(value) || value.length() < 7) {
            return value;
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }

    private String maskIp(String value, boolean sensitive) {
        if (sensitive || isBlank(value)) {
            return value;
        }
        String[] parts = value.split("\\.");
        if (parts.length == 4) {
            return parts[0] + "." + parts[1] + ".*.*";
        }
        return "***";
    }

    private static String safeUpper(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }

    private static String defaultIfBlank(String value, String defaultValue) {
        return isBlank(value) ? defaultValue : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private JsonNode parseJson(String value) {
        if (isBlank(value)) {
            return null;
        }
        try {
            return objectMapper.readTree(value);
        } catch (Exception ex) {
            return null;
        }
    }

    private void compareJson(String path, JsonNode beforeNode, JsonNode afterNode, List<AuditDiffEntry> entries) {
        if (beforeNode == null && afterNode == null) {
            return;
        }
        if (beforeNode == null) {
            entries.add(newDiff(path, "ADD", null, stringifyNode(afterNode)));
            return;
        }
        if (afterNode == null) {
            entries.add(newDiff(path, "REMOVE", stringifyNode(beforeNode), null));
            return;
        }
        if (beforeNode.isValueNode() || afterNode.isValueNode()) {
            if (!beforeNode.equals(afterNode)) {
                entries.add(newDiff(path, "MODIFY", stringifyNode(beforeNode), stringifyNode(afterNode)));
            }
            return;
        }
        if (beforeNode.isArray() || afterNode.isArray()) {
            int beforeSize = beforeNode.isArray() ? beforeNode.size() : 0;
            int afterSize = afterNode.isArray() ? afterNode.size() : 0;
            int max = Math.max(beforeSize, afterSize);
            for (int i = 0; i < max; i++) {
                JsonNode beforeItem = i < beforeSize ? beforeNode.get(i) : null;
                JsonNode afterItem = i < afterSize ? afterNode.get(i) : null;
                compareJson(path + "[" + i + "]", beforeItem, afterItem, entries);
            }
            return;
        }
        if (beforeNode.isObject() && afterNode.isObject()) {
            Set<String> fields = new LinkedHashSet<>();
            for (Iterator<String> it = beforeNode.fieldNames(); it.hasNext();) {
                fields.add(it.next());
            }
            for (Iterator<String> it = afterNode.fieldNames(); it.hasNext();) {
                fields.add(it.next());
            }
            for (String field : fields) {
                compareJson(path + "." + field, beforeNode.get(field), afterNode.get(field), entries);
            }
            return;
        }
        if (!beforeNode.equals(afterNode)) {
            entries.add(newDiff(path, "MODIFY", stringifyNode(beforeNode), stringifyNode(afterNode)));
        }
    }

    private AuditDiffEntry newDiff(String path, String type, String beforeValue, String afterValue) {
        AuditDiffEntry entry = new AuditDiffEntry();
        entry.setPath(path);
        entry.setChangeType(type);
        entry.setBeforeValue(beforeValue);
        entry.setAfterValue(afterValue);
        return entry;
    }

    private String stringifyNode(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            if (node.isTextual()) {
                return node.asText();
            }
            return objectMapper.writeValueAsString(node);
        } catch (Exception ex) {
            return node.toString();
        }
    }

    private Map<Long, String> loadActorNameMap(List<AuditEventEntity> rows) {
        Map<Long, String> map = new HashMap<>();
        if (rows == null || rows.isEmpty()) {
            return map;
        }

        Set<Long> actorIds = new LinkedHashSet<>();
        for (AuditEventEntity row : rows) {
            if (row == null) continue;
            Long actorId = row.getActorId();
            if (actorId != null && actorId > 0) {
                actorIds.add(actorId);
            }
        }
        if (actorIds.isEmpty()) {
            return map;
        }

        List<UserEntity> users = userRepository.findAllById(actorIds);
        for (UserEntity user : users) {
            if (user == null || user.getId() == null) continue;
            map.put(user.getId(), user.getName());
        }
        return map;
    }

    private String resolveActorName(Long actorId, String actorName, Map<Long, String> actorNameMap) {
        if (!isBlank(actorName)) {
            return actorName;
        }
        if (actorId == null || actorId <= 0) {
            return actorName;
        }
        if (actorNameMap == null || actorNameMap.isEmpty()) {
            return actorName;
        }
        String resolved = actorNameMap.get(actorId);
        return isBlank(resolved) ? actorName : resolved;
    }
}
