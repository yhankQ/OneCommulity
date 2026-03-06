package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminGlobalSearchService;
import com.onecommunity.property.common.ApiResponse;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/search")
public class AdminSearchController {

    private final AdminGlobalSearchService adminGlobalSearchService;

    public AdminSearchController(AdminGlobalSearchService adminGlobalSearchService) {
        this.adminGlobalSearchService = adminGlobalSearchService;
    }

    @GetMapping("/global")
    public ApiResponse<Map<String, Object>> globalSearch(
        @RequestParam(name = "q", required = false) String keyword,
        @RequestParam(name = "limit", required = false) Integer limit
    ) {
        return ApiResponse.ok(adminGlobalSearchService.search(keyword, limit));
    }
}
