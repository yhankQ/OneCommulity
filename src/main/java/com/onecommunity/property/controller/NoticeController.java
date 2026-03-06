package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.NoticeService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.NoticeCloneRequest;
import com.onecommunity.property.controller.dto.NoticeConfirmRequest;
import com.onecommunity.property.controller.dto.NoticeCreateRequest;
import com.onecommunity.property.controller.dto.NoticeOperateRequest;
import com.onecommunity.property.controller.dto.NoticePublishRequest;
import com.onecommunity.property.controller.dto.NoticeRepublishRequest;
import com.onecommunity.property.controller.dto.NoticeReceiptRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@RequestBody @Valid NoticeCreateRequest request) {
        var notice = noticeService.create(request);
        return ApiResponse.ok(Map.of("noticeId", notice.getId(), "status", notice.getStatus(), "publishedAt", notice.getCreatedAt()));
    }

    @GetMapping
    public ApiResponse<Object> list(@RequestParam(name = "userId", required = false) Long userId) {
        return ApiResponse.ok(noticeService.listPublished(userId));
    }

    @GetMapping("/admin/history")
    public ApiResponse<Object> adminHistory(@RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "level", required = false) String level,
        @RequestParam(name = "keyword", required = false) String keyword) {
        return ApiResponse.ok(noticeService.listAdminHistory(status, level, keyword));
    }

    @GetMapping("/admin/{id}")
    public ApiResponse<Map<String, Object>> adminDetail(@PathVariable("id") Long id) {
        return ApiResponse.ok(noticeService.adminDetail(id));
    }

    @GetMapping("/admin/{id}/operation-logs")
    public ApiResponse<List<?>> operationLogs(@PathVariable("id") Long id) {
        return ApiResponse.ok(noticeService.listOperationLogs(id));
    }

    @GetMapping("/admin/{id}/readers")
    public ApiResponse<Map<String, Object>> readers(@PathVariable("id") Long id,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "receiptType", required = false) String receiptType,
        @RequestParam(name = "keyword", required = false) String keyword) {
        return ApiResponse.ok(noticeService.readers(id, page, size, receiptType, keyword));
    }

    @PostMapping("/{id}/receipt")
    public ApiResponse<Object> receipt(@PathVariable("id") Long id, @RequestBody @Valid NoticeReceiptRequest request,
        HttpServletRequest servletRequest) {
        return ApiResponse.ok(noticeService.writeReceipt(id, request.getUserId(), request.getReceiptType(),
            servletRequest.getHeader("User-Agent"), servletRequest.getRemoteAddr()));
    }

    @PostMapping("/{id}/confirm")
    public ApiResponse<Object> confirm(@PathVariable("id") Long id, @RequestBody @Valid NoticeConfirmRequest request,
        HttpServletRequest servletRequest) {
        return ApiResponse.ok(noticeService.confirm(id, request.getUserId(), servletRequest.getHeader("User-Agent"),
            servletRequest.getRemoteAddr()));
    }

    @PostMapping("/{id}/attachments")
    public ApiResponse<Object> uploadAttachment(@PathVariable("id") Long id,
        @RequestParam("file") MultipartFile file,
        @RequestParam(name = "uploadedBy", required = false) Long uploadedBy) {
        return ApiResponse.ok(noticeService.addAttachment(id, file, uploadedBy));
    }

    @GetMapping("/{id}/stats")
    public ApiResponse<Map<String, Object>> stats(@PathVariable("id") Long id) {
        return ApiResponse.ok(noticeService.stats(id));
    }

    @PostMapping("/{id}/revoke")
    public ApiResponse<Object> revoke(@PathVariable("id") Long id, @RequestBody @Valid NoticeOperateRequest request) {
        return ApiResponse.ok(noticeService.revoke(id, request.getOperatorId()));
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<Object> publishDraft(@PathVariable("id") Long id, @RequestBody @Valid NoticePublishRequest request) {
        return ApiResponse.ok(noticeService.publishDraft(id, request.getOperatorId()));
    }

    @PostMapping("/{id}/republish")
    public ApiResponse<Object> republish(@PathVariable("id") Long id, @RequestBody @Valid NoticeRepublishRequest request) {
        return ApiResponse.ok(noticeService.republish(id, request));
    }

    @PostMapping("/{id}/clone")
    public ApiResponse<Object> cloneAsNew(@PathVariable("id") Long id, @RequestBody @Valid NoticeCloneRequest request) {
        return ApiResponse.ok(noticeService.cloneAsNew(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id,
        @RequestParam(name = "operatorId") Long operatorId) {
        noticeService.delete(id, operatorId);
        return ApiResponse.ok(null);
    }
}
