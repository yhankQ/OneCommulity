package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.ImService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.ImMarkReadRequest;
import com.onecommunity.property.controller.dto.ImMessageSendRequest;
import com.onecommunity.property.domain.entity.ImMessageEntity;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/im")
public class ImController {

    private final ImService imService;

    public ImController(ImService imService) {
        this.imService = imService;
    }

    @PostMapping("/sessions/by-work-order/{workOrderId}")
    public ApiResponse<Object> byWorkOrder(@PathVariable("workOrderId") Long workOrderId) {
        return ApiResponse.ok(imService.getOrCreateByWorkOrder(workOrderId));
    }

    @GetMapping("/sessions/by-work-order/{workOrderId}")
    public ApiResponse<Object> byWorkOrderOnly(@PathVariable("workOrderId") Long workOrderId) {
        return ApiResponse.ok(imService.findByWorkOrder(workOrderId));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ApiResponse<Object> messages(@PathVariable("sessionId") Long sessionId) {
        return ApiResponse.ok(imService.listMessages(sessionId));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ApiResponse<Object> send(@PathVariable("sessionId") Long sessionId, @RequestBody @Valid ImMessageSendRequest request) {
        ImMessageEntity entity = new ImMessageEntity();
        entity.setSenderId(request.getSenderId());
        entity.setMsgType(request.getMsgType());
        entity.setContent(request.getContent());
        return ApiResponse.ok(imService.send(sessionId, entity));
    }

    @GetMapping("/sessions/{sessionId}/unread-count")
    public ApiResponse<Object> unreadCount(@PathVariable("sessionId") Long sessionId,
        @RequestParam(name = "userId") Long userId) {
        return ApiResponse.ok(imService.unreadCount(sessionId, userId));
    }

    @PostMapping("/sessions/{sessionId}/mark-read")
    public ApiResponse<Object> markRead(@PathVariable("sessionId") Long sessionId,
        @RequestBody @Valid ImMarkReadRequest request) {
        return ApiResponse.ok(imService.markRead(sessionId, request.getUserId()));
    }

    @GetMapping("/notifications")
    public ApiResponse<Object> notifications(@RequestParam(name = "userId") Long userId) {
        return ApiResponse.ok(imService.notifications(userId));
    }
}
