package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AlertService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AlertSmsTestRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping("/sms/test")
    public ApiResponse<Object> smsTest(@RequestBody @Valid AlertSmsTestRequest request) {
        return ApiResponse.ok(alertService.smsTest(request));
    }

    @GetMapping("/events")
    public ApiResponse<Object> events(@RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "type", required = false) String type,
        @RequestParam(name = "status", required = false) String status) {
        return ApiResponse.ok(alertService.events(page, size, type, status));
    }

    @GetMapping("/events/{id}")
    public ApiResponse<Object> eventDetail(@PathVariable("id") Long id) {
        return ApiResponse.ok(alertService.eventDetail(id));
    }
}
