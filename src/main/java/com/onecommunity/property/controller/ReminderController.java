package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.ReminderService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.ReminderReadRequest;
import com.onecommunity.property.domain.entity.MessageReminderEntity;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    public ApiResponse<PagedResponse<MessageReminderEntity>> list(
        @RequestParam(name = "userId") Long userId,
        @RequestParam(name = "unreadOnly", required = false) Boolean unreadOnly,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(reminderService.list(userId, unreadOnly, page, size));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Object>> unreadCount(@RequestParam(name = "userId") Long userId) {
        return ApiResponse.ok(Map.of("userId", userId, "unreadCount", reminderService.unreadCount(userId)));
    }

    @PostMapping("/mark-read")
    public ApiResponse<Map<String, Object>> markRead(@RequestParam(name = "userId") Long userId,
        @RequestBody(required = false) ReminderReadRequest request) {
        int count = reminderService.markRead(userId, request == null ? null : request.getReminderIds());
        return ApiResponse.ok(Map.of("readCount", count));
    }
}
