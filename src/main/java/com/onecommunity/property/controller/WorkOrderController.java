package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.WorkOrderAttachmentService;
import com.onecommunity.property.application.service.WorkOrderRatingService;
import com.onecommunity.property.application.service.WorkOrderService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AppealRequest;
import com.onecommunity.property.controller.dto.AssignRequest;
import com.onecommunity.property.controller.dto.ClaimRequest;
import com.onecommunity.property.controller.dto.CompleteRequest;
import com.onecommunity.property.controller.dto.EvaluateRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.ProcessLogCreateRequest;
import com.onecommunity.property.controller.dto.StaffRatingRankItem;
import com.onecommunity.property.controller.dto.StaffRatingTrendItem;
import com.onecommunity.property.controller.dto.SupervisionResultRequest;
import com.onecommunity.property.controller.dto.WorkOrderBatchAssignRequest;
import com.onecommunity.property.controller.dto.WorkOrderCreateRequest;
import com.onecommunity.property.controller.dto.WorkOrderEvaluationDetailResponse;
import com.onecommunity.property.controller.dto.WorkOrderRatingSummaryResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

    private final WorkOrderService workOrderService;
    private final WorkOrderAttachmentService workOrderAttachmentService;
    private final WorkOrderRatingService workOrderRatingService;

    public WorkOrderController(WorkOrderService workOrderService, WorkOrderAttachmentService workOrderAttachmentService,
        WorkOrderRatingService workOrderRatingService) {
        this.workOrderService = workOrderService;
        this.workOrderAttachmentService = workOrderAttachmentService;
        this.workOrderRatingService = workOrderRatingService;
    }

    @PostMapping
    public ApiResponse<Object> create(@RequestBody @Valid WorkOrderCreateRequest request) {
        return ApiResponse.ok(workOrderService.create(request));
    }

    @GetMapping
    public ApiResponse<Object> list(@RequestParam(name = "ownerId", required = false) Long ownerId,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "category", required = false) String category,
        @RequestParam(name = "assigneeId", required = false) Long assigneeId,
        @RequestParam(name = "houseId", required = false) Long houseId,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "sort", required = false) String sort) {
        return ApiResponse.ok(workOrderService.list(ownerId, status, category, assigneeId, houseId, page, size, sort));
    }

    @GetMapping("/dashboard/summary")
    public ApiResponse<Object> dashboardSummary() {
        return ApiResponse.ok(workOrderService.dashboardSummary());
    }

    @GetMapping("/dashboard/kanban")
    public ApiResponse<Object> dashboardKanban(@RequestParam(name = "overdueOnly", required = false) Boolean overdueOnly,
        @RequestParam(name = "category", required = false) String category,
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "houseId", required = false) Long houseId,
        @RequestParam(name = "minStar", required = false) Integer minStar,
        @RequestParam(name = "maxStar", required = false) Integer maxStar) {
        return ApiResponse.ok(workOrderService.dashboardKanban(overdueOnly, category, from, to, houseId, minStar, maxStar));
    }

    @GetMapping("/{id}")
    public ApiResponse<Object> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(workOrderService.detail(id));
    }

    @GetMapping("/{id}/timeline")
    public ApiResponse<Object> timeline(@PathVariable("id") Long id) {
        return ApiResponse.ok(workOrderService.timeline(id));
    }

    @PostMapping("/{id}/claim")
    public ApiResponse<Object> claim(@PathVariable("id") Long id, @RequestBody @Valid ClaimRequest request) {
        return ApiResponse.ok(workOrderService.claim(id, request.getStaffId()));
    }

    @PostMapping("/{id}/assign")
    public ApiResponse<Object> assign(@PathVariable("id") Long id, @RequestBody @Valid AssignRequest request) {
        return ApiResponse.ok(workOrderService.assign(id, request));
    }

    @PostMapping("/batch-assign")
    public ApiResponse<Object> batchAssign(@RequestBody @Valid WorkOrderBatchAssignRequest request) {
        return ApiResponse.ok(workOrderService.batchAssign(request.getWorkOrderIds(), request.getAssign()));
    }

    @PostMapping("/{id}/process-logs")
    public ApiResponse<Object> processLog(@PathVariable("id") Long id, @RequestBody @Valid ProcessLogCreateRequest request) {
        return ApiResponse.ok(workOrderService.addProcessLog(id, request));
    }

    @PostMapping("/{id}/complete")
    public ApiResponse<Object> complete(@PathVariable("id") Long id, @RequestBody @Valid CompleteRequest request) {
        return ApiResponse.ok(workOrderService.complete(id, request.getOperatorId()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id,
        @RequestParam(name = "operatorId") Long operatorId) {
        workOrderService.delete(id, operatorId);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/evaluate")
    public ApiResponse<Object> evaluate(@PathVariable("id") Long id, @RequestBody @Valid EvaluateRequest request) {
        return ApiResponse.ok(
            workOrderService.evaluate(id, request.getOwnerId(), request.getStar(), request.getCommentText(), request.getTagIds()));
    }

    @PutMapping("/{id}/evaluate")
    public ApiResponse<Object> updateEvaluate(@PathVariable("id") Long id, @RequestBody @Valid EvaluateRequest request) {
        return ApiResponse.ok(workOrderService.updateEvaluation(id, request.getOwnerId(), request.getStar(),
            request.getCommentText(), request.getTagIds()));
    }

    @GetMapping("/{id}/evaluation")
    public ApiResponse<WorkOrderEvaluationDetailResponse> getEvaluation(@PathVariable("id") Long id,
        @RequestParam(name = "ownerId", required = false) Long ownerId) {
        return ApiResponse.ok(workOrderService.getEvaluation(id, ownerId));
    }

    @PostMapping("/{id}/appeals")
    public ApiResponse<Object> appeal(@PathVariable("id") Long id, @RequestBody @Valid AppealRequest request) {
        return ApiResponse.ok(workOrderService.appeal(id, request.getOwnerId(), request.getReason()));
    }

    @GetMapping("/{id}/supervision")
    public ApiResponse<Object> supervision(@PathVariable("id") Long id) {
        return ApiResponse.ok(workOrderService.supervision(id));
    }

    @PostMapping("/{id}/supervision-result")
    public ApiResponse<Object> supervisionResult(@PathVariable("id") Long id,
        @RequestBody @Valid SupervisionResultRequest request) {
        return ApiResponse.ok(workOrderService.saveSupervisionResult(id, request.getOperatorId(), request.getResultText(),
            request.getStatus()));
    }

    @GetMapping("/ratings/ranking")
    public ApiResponse<PagedResponse<StaffRatingRankItem>> ratingRanking(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "department", required = false) String department,
        @RequestParam(name = "staffId", required = false) Long staffId,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size) {
        return ApiResponse.ok(workOrderRatingService.ranking(from, to, department, staffId, page, size));
    }

    @GetMapping("/evaluation-tags")
    public ApiResponse<Object> evaluationTags() {
        return ApiResponse.ok(workOrderRatingService.listTags(true));
    }

    @GetMapping("/ratings/staff/{staffId}/trend")
    public ApiResponse<List<StaffRatingTrendItem>> ratingTrend(@PathVariable("staffId") Long staffId,
        @RequestParam(name = "days", defaultValue = "30") int days) {
        return ApiResponse.ok(workOrderRatingService.trend(staffId, days));
    }

    @GetMapping("/ratings/summary")
    public ApiResponse<WorkOrderRatingSummaryResponse> ratingSummary(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to) {
        return ApiResponse.ok(workOrderRatingService.summary(from, to));
    }

    @PostMapping("/jobs/auto-close")
    public ApiResponse<Void> autoClose() {
        workOrderService.autoCloseCompletedJob();
        return ApiResponse.ok(null);
    }

    @PostMapping("/attachments/upload")
    public ApiResponse<Object> uploadAttachment(@RequestParam("file") MultipartFile file,
        @RequestParam(name = "uploaderId", required = false) Long uploaderId) {
        return ApiResponse.ok(workOrderAttachmentService.upload(file, uploaderId));
    }

    @GetMapping("/{id}/attachments")
    public ApiResponse<Object> listAttachments(@PathVariable("id") Long id,
        @RequestParam(name = "requesterId") Long requesterId) {
        return ApiResponse.ok(workOrderAttachmentService.listByWorkOrder(id, requesterId));
    }

    @GetMapping("/attachments/{attachmentId}/content")
    public ResponseEntity<byte[]> attachmentContent(@PathVariable("attachmentId") Long attachmentId,
        @RequestParam(name = "requesterId") Long requesterId) {
        var attachment = workOrderAttachmentService.get(attachmentId, requesterId);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(attachment.getContentType());
        } catch (Exception ex) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
            .contentType(mediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + attachment.getFileName() + "\"")
            .body(attachment.getFileData());
    }
}
