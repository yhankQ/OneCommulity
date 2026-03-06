package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AuditRiskService;
import com.onecommunity.property.application.service.AuditService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AuditEventQueryRequest;
import com.onecommunity.property.controller.dto.AuditEventResponse;
import com.onecommunity.property.controller.dto.AuditDiffEntry;
import com.onecommunity.property.controller.dto.AuditLoginEventQueryRequest;
import com.onecommunity.property.controller.dto.AuditLoginEventResponse;
import com.onecommunity.property.controller.dto.AuditReplayNode;
import com.onecommunity.property.controller.dto.AuditRiskAlertResponse;
import com.onecommunity.property.controller.dto.AuditRiskAlertUpdateRequest;
import com.onecommunity.property.controller.dto.AuditSummaryResponse;
import com.onecommunity.property.controller.dto.PagedResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {

    private final AuditService auditService;
    private final AuditRiskService auditRiskService;

    public AdminAuditController(AuditService auditService, AuditRiskService auditRiskService) {
        this.auditService = auditService;
        this.auditRiskService = auditRiskService;
    }

    @GetMapping("/events")
    public ApiResponse<PagedResponse<AuditEventResponse>> events(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "module", required = false) String module,
        @RequestParam(name = "eventType", required = false) String eventType,
        @RequestParam(name = "action", required = false) String action,
        @RequestParam(name = "result", required = false) String result,
        @RequestParam(name = "riskLevel", required = false) String riskLevel,
        @RequestParam(name = "actorId", required = false) Long actorId,
        @RequestParam(name = "targetType", required = false) String targetType,
        @RequestParam(name = "targetId", required = false) Long targetId,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "traceId", required = false) String traceId,
        @RequestParam(name = "sensitive", defaultValue = "true") boolean sensitive,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        AuditEventQueryRequest request = new AuditEventQueryRequest();
        request.setFrom(from);
        request.setTo(to);
        request.setModule(module);
        request.setEventType(eventType);
        request.setAction(action);
        request.setResult(result);
        request.setRiskLevel(riskLevel);
        request.setActorId(actorId);
        request.setTargetType(targetType);
        request.setTargetId(targetId);
        request.setKeyword(keyword);
        request.setTraceId(traceId);
        request.setPage(page);
        request.setSize(size);
        return ApiResponse.ok(auditService.listEvents(request, sensitive));
    }

    @GetMapping("/events/{id}")
    public ApiResponse<AuditEventResponse> eventDetail(
        @PathVariable("id") Long id,
        @RequestParam(name = "sensitive", defaultValue = "true") boolean sensitive
    ) {
        return ApiResponse.ok(auditService.detail(id, sensitive));
    }

    @GetMapping("/login-events")
    public ApiResponse<PagedResponse<AuditLoginEventResponse>> loginEvents(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "userId", required = false) Long userId,
        @RequestParam(name = "mobile", required = false) String mobile,
        @RequestParam(name = "loginType", required = false) String loginType,
        @RequestParam(name = "result", required = false) String result,
        @RequestParam(name = "ipAddress", required = false) String ipAddress,
        @RequestParam(name = "sensitive", defaultValue = "true") boolean sensitive,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        AuditLoginEventQueryRequest request = new AuditLoginEventQueryRequest();
        request.setFrom(from);
        request.setTo(to);
        request.setUserId(userId);
        request.setMobile(mobile);
        request.setLoginType(loginType);
        request.setResult(result);
        request.setIpAddress(ipAddress);
        request.setPage(page);
        request.setSize(size);
        return ApiResponse.ok(auditService.listLoginEvents(request, sensitive));
    }

    @GetMapping("/summary")
    public ApiResponse<AuditSummaryResponse> summary(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to
    ) {
        return ApiResponse.ok(auditService.summary(from, to));
    }

    @GetMapping("/replay")
    public ApiResponse<List<AuditReplayNode>> replay(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "actorId", required = false) Long actorId,
        @RequestParam(name = "actorRole", required = false) String actorRole,
        @RequestParam(name = "module", required = false) String module,
        @RequestParam(name = "riskLevel", required = false) String riskLevel,
        @RequestParam(name = "traceId", required = false) String traceId
    ) {
        return ApiResponse.ok(auditService.replay(from, to, actorId, actorRole, module, riskLevel, traceId));
    }

    @GetMapping("/diff")
    public ApiResponse<List<AuditDiffEntry>> diff(@RequestParam("eventId") Long eventId) {
        return ApiResponse.ok(auditService.diff(eventId));
    }

    @GetMapping("/risk-alerts")
    public ApiResponse<PagedResponse<AuditRiskAlertResponse>> riskAlerts(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "ruleCode", required = false) String ruleCode,
        @RequestParam(name = "riskLevel", required = false) String riskLevel,
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(auditRiskService.list(status, ruleCode, riskLevel, from, to, page, size));
    }

    @PatchMapping("/risk-alerts/{id}")
    public ApiResponse<AuditRiskAlertResponse> updateRiskAlert(
        @PathVariable("id") Long id,
        @RequestBody @Valid AuditRiskAlertUpdateRequest request
    ) {
        return ApiResponse.ok(auditRiskService.updateStatus(id, request.getStatus(), request.getHandlerId(), request.getNote()));
    }
}
