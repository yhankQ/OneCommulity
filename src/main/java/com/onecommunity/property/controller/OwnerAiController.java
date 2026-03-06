package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminAiService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.OwnerAiImageSummaryRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner/ai")
public class OwnerAiController {

    private final AdminAiService adminAiService;

    public OwnerAiController(AdminAiService adminAiService) {
        this.adminAiService = adminAiService;
    }

    @PostMapping("/image-summary")
    public ApiResponse<Object> imageSummary(@RequestBody @Valid OwnerAiImageSummaryRequest request) {
        return ApiResponse.ok(adminAiService.summarizeOwnerImages(request));
    }
}
