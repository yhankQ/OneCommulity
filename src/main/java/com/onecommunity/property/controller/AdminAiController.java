package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminAiService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AdminAiChatRequest;
import com.onecommunity.property.controller.dto.AdminAiProviderConfigSaveRequest;
import com.onecommunity.property.controller.dto.AdminAiSummaryRecordSaveRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai")
public class AdminAiController {

    private final AdminAiService adminAiService;

    public AdminAiController(AdminAiService adminAiService) {
        this.adminAiService = adminAiService;
    }

    @GetMapping("/providers")
    public ApiResponse<Object> listProviders() {
        return ApiResponse.ok(adminAiService.listProviderConfigs());
    }

    @GetMapping("/providers/active")
    public ApiResponse<Object> activeProvider() {
        return ApiResponse.ok(adminAiService.activeProvider());
    }

    @PostMapping("/providers")
    public ApiResponse<Object> saveProvider(@RequestBody @Valid AdminAiProviderConfigSaveRequest request) {
        return ApiResponse.ok(adminAiService.saveProviderConfig(request));
    }

    @PostMapping("/providers/{providerCode}/activate")
    public ApiResponse<Object> activateProvider(@PathVariable("providerCode") String providerCode) {
        return ApiResponse.ok(adminAiService.activateProvider(providerCode));
    }

    @DeleteMapping("/providers/{providerCode}")
    public ApiResponse<Object> deleteProvider(@PathVariable("providerCode") String providerCode) {
        adminAiService.deleteProvider(providerCode);
        return ApiResponse.ok(null);
    }

    @PostMapping("/chat")
    public ApiResponse<Object> chat(@RequestBody @Valid AdminAiChatRequest request) {
        return ApiResponse.ok(adminAiService.chat(request));
    }

    @PostMapping("/summaries")
    public ApiResponse<Object> saveSummary(@RequestBody @Valid AdminAiSummaryRecordSaveRequest request) {
        return ApiResponse.ok(adminAiService.saveSummaryRecord(request));
    }

    @GetMapping("/summaries")
    public ApiResponse<Object> listSummaries(
        @RequestParam(value = "moduleCode", required = false) String moduleCode,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(adminAiService.listSummaryRecords(moduleCode, page, size));
    }
}
