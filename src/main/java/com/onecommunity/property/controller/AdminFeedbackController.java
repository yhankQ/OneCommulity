package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.OwnerFeedbackService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AdminFeedbackAcceptRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackAssignRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackBatchRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackCloseRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackProcessConfigSaveRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackProcessRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackRejectRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackReplyRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackTemplateSaveRequest;
import com.onecommunity.property.controller.dto.AdminFeedbackTypeConfigSaveRequest;
import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/feedback")
public class AdminFeedbackController {

    private final OwnerFeedbackService ownerFeedbackService;

    public AdminFeedbackController(OwnerFeedbackService ownerFeedbackService) {
        this.ownerFeedbackService = ownerFeedbackService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "type", required = false) String typeCode,
        @RequestParam(name = "urgency", required = false) String urgencyCode,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "location", required = false) String locationKeyword,
        @RequestParam(name = "quickFilter", required = false) String quickFilter,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(ownerFeedbackService.adminList(status, typeCode, urgencyCode, keyword, locationKeyword, quickFilter, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<Object> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(ownerFeedbackService.adminDetail(id));
    }

    @PostMapping("/{id}/accept")
    public ApiResponse<Object> accept(@PathVariable("id") Long id, @RequestBody AdminFeedbackAcceptRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminAccept(id, request.getOperatorId(), request.getAssigneeId(), request.getAssigneeName(), request.getNoteText()));
    }

    @PostMapping("/{id}/assign")
    public ApiResponse<Object> assign(@PathVariable("id") Long id, @RequestBody AdminFeedbackAssignRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminAssign(id, request.getOperatorId(), request.getAssigneeId(), request.getAssigneeName(), request.getNoteText()));
    }

    @PostMapping("/{id}/process")
    public ApiResponse<Object> process(@PathVariable("id") Long id, @RequestBody AdminFeedbackProcessRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminProcess(
            id,
            request.getOperatorId(),
            request.getOperatorName(),
            request.getContentText(),
            request.getNextStatus(),
            request.getAttachmentUrls()
        ));
    }

    @PostMapping("/{id}/reply")
    public ApiResponse<Object> reply(@PathVariable("id") Long id, @RequestBody AdminFeedbackReplyRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminReply(
            id,
            request.getOperatorId(),
            request.getOperatorName(),
            request.getContentText(),
            request.getPrivateReply(),
            request.getAttachmentUrls()
        ));
    }

    @PostMapping("/{id}/close")
    public ApiResponse<Object> close(@PathVariable("id") Long id, @RequestBody AdminFeedbackCloseRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminClose(id, request.getOperatorId(), request.getOperatorName(), request.getSummaryText()));
    }

    @PostMapping("/{id}/reject")
    public ApiResponse<Object> reject(@PathVariable("id") Long id, @RequestBody AdminFeedbackRejectRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminReject(id, request.getOperatorId(), request.getOperatorName(), request.getReasonText()));
    }

    @PostMapping("/batch-assign")
    public ApiResponse<Object> batchAssign(@RequestBody AdminFeedbackBatchRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminBatchAssign(
            request.getIds(),
            request.getOperatorId(),
            request.getAssigneeId(),
            request.getAssigneeName(),
            request.getNoteText()
        ));
    }

    @PostMapping("/batch-close")
    public ApiResponse<Object> batchClose(@RequestBody AdminFeedbackBatchRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminBatchClose(
            request.getIds(),
            request.getOperatorId(),
            request.getOperatorName(),
            request.getSummaryText()
        ));
    }

    @PostMapping("/{id}/to-work-order")
    public ApiResponse<Object> toWorkOrder(@PathVariable("id") Long id, @RequestParam("operatorId") Long operatorId) {
        return ApiResponse.ok(ownerFeedbackService.convertToWorkOrder(id, operatorId));
    }

    @GetMapping("/stats/summary")
    public ApiResponse<Object> statsSummary(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to
    ) {
        return ApiResponse.ok(ownerFeedbackService.adminStatsSummary(from, to));
    }

    @GetMapping("/stats/trend")
    public ApiResponse<Object> statsTrend(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "granularity", defaultValue = "DAY") String granularity
    ) {
        return ApiResponse.ok(ownerFeedbackService.adminStatsTrend(from, to, granularity));
    }

    @GetMapping("/stats/type-distribution")
    public ApiResponse<Object> statsTypeDistribution(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to
    ) {
        return ApiResponse.ok(ownerFeedbackService.adminStatsTypeDistribution(from, to));
    }

    @GetMapping("/stats/hotspots")
    public ApiResponse<Object> statsHotspots(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to
    ) {
        return ApiResponse.ok(ownerFeedbackService.adminStatsHotspots(from, to));
    }

    @GetMapping("/stats/staff-benchmark")
    public ApiResponse<Object> statsStaffBenchmark(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to
    ) {
        return ApiResponse.ok(ownerFeedbackService.adminStatsStaffBenchmark(from, to));
    }

    @GetMapping("/configs/types")
    public ApiResponse<Object> listTypeConfig(@RequestParam(name = "enabledOnly", required = false) Boolean enabledOnly) {
        return ApiResponse.ok(ownerFeedbackService.adminListTypeConfig(enabledOnly));
    }

    @PostMapping("/configs/types")
    public ApiResponse<Object> saveTypeConfig(@RequestBody AdminFeedbackTypeConfigSaveRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminSaveTypeConfig(
            request.getId(),
            request.getTypeCode(),
            request.getSubTypeCode(),
            request.getSubTypeName(),
            request.getEnabled(),
            request.getSortNo()
        ));
    }

    @GetMapping("/configs/process")
    public ApiResponse<Object> listProcessConfig() {
        return ApiResponse.ok(ownerFeedbackService.adminListProcessConfig());
    }

    @PostMapping("/configs/process")
    public ApiResponse<Object> saveProcessConfig(@RequestBody AdminFeedbackProcessConfigSaveRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminSaveProcessConfig(
            request.getTypeCode(),
            request.getLimitHours(),
            request.getUrgeMaxCount(),
            request.getOvertimeAutoRemind(),
            request.getOvertimeAutoEscalate()
        ));
    }

    @GetMapping("/configs/reply-templates")
    public ApiResponse<Object> listReplyTemplates(@RequestParam(name = "enabledOnly", required = false) Boolean enabledOnly) {
        return ApiResponse.ok(ownerFeedbackService.adminListReplyTemplates(enabledOnly));
    }

    @PostMapping("/configs/reply-templates")
    public ApiResponse<Object> saveReplyTemplate(@RequestBody AdminFeedbackTemplateSaveRequest request) {
        return ApiResponse.ok(ownerFeedbackService.adminSaveReplyTemplate(
            request.getId(),
            request.getTemplateName(),
            request.getTemplateText(),
            request.getEnabled(),
            request.getSortNo()
        ));
    }
}
