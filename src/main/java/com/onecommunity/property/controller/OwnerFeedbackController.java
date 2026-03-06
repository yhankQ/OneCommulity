package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.OwnerFeedbackService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.OwnerFeedbackCommentRequest;
import com.onecommunity.property.controller.dto.OwnerFeedbackCreateRequest;
import com.onecommunity.property.controller.dto.OwnerFeedbackEvaluateRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner/feedback")
public class OwnerFeedbackController {

    private final OwnerFeedbackService ownerFeedbackService;

    public OwnerFeedbackController(OwnerFeedbackService ownerFeedbackService) {
        this.ownerFeedbackService = ownerFeedbackService;
    }

    @PostMapping
    public ApiResponse<Object> create(@RequestBody OwnerFeedbackCreateRequest request) {
        return ApiResponse.ok(ownerFeedbackService.ownerCreate(
            request.getOwnerId(),
            request.getTypeCode(),
            request.getSubTypeCode(),
            request.getTitle(),
            request.getContentText(),
            request.getLocationText(),
            request.getAnonymousFlag(),
            request.getConfidentialFlag(),
            request.getMediaUrls(),
            request.getExpectedTimeCode(),
            request.getUrgencyCode()
        ));
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam("ownerId") Long ownerId,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(ownerFeedbackService.ownerList(ownerId, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<Object> detail(@PathVariable("id") Long id, @RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(ownerFeedbackService.ownerDetail(ownerId, id));
    }

    @PostMapping("/{id}/urge")
    public ApiResponse<Object> urge(@PathVariable("id") Long id, @RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(ownerFeedbackService.ownerUrge(ownerId, id));
    }

    @PostMapping("/{id}/comment")
    public ApiResponse<Object> comment(@PathVariable("id") Long id, @RequestBody OwnerFeedbackCommentRequest request) {
        return ApiResponse.ok(ownerFeedbackService.ownerComment(request.getOwnerId(), id, request.getContentText()));
    }

    @PostMapping("/{id}/evaluate")
    public ApiResponse<Object> evaluate(@PathVariable("id") Long id, @RequestBody OwnerFeedbackEvaluateRequest request) {
        return ApiResponse.ok(ownerFeedbackService.ownerEvaluate(request.getOwnerId(), id, request.getStar(), request.getEvaluateText()));
    }

    @GetMapping("/configs/types")
    public ApiResponse<Object> typeConfigs() {
        return ApiResponse.ok(ownerFeedbackService.ownerListEnabledTypeConfig());
    }

    @GetMapping("/configs/reply-templates")
    public ApiResponse<Object> replyTemplates() {
        return ApiResponse.ok(ownerFeedbackService.ownerListEnabledReplyTemplates());
    }
}
