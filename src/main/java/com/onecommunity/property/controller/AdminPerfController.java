package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminPerfService;
import com.onecommunity.property.common.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/perf")
public class AdminPerfController {

    private final AdminPerfService adminPerfService;

    public AdminPerfController(AdminPerfService adminPerfService) {
        this.adminPerfService = adminPerfService;
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview(@RequestParam(name = "hours", defaultValue = "24") int hours) {
        return ApiResponse.ok(adminPerfService.overview(hours));
    }

    @GetMapping("/trends")
    public ApiResponse<List<Map<String, Object>>> trends(@RequestParam(name = "minutes", defaultValue = "120") int minutes) {
        return ApiResponse.ok(adminPerfService.trends(minutes));
    }

    @GetMapping("/slow-apis")
    public ApiResponse<List<Map<String, Object>>> slowApis(
        @RequestParam(name = "hours", defaultValue = "24") int hours,
        @RequestParam(name = "limit", defaultValue = "50") int limit
    ) {
        return ApiResponse.ok(adminPerfService.slowApis(hours, limit));
    }

    @GetMapping("/slow-sql")
    public ApiResponse<List<Map<String, Object>>> slowSql(
        @RequestParam(name = "hours", defaultValue = "24") int hours,
        @RequestParam(name = "limit", defaultValue = "50") int limit
    ) {
        return ApiResponse.ok(adminPerfService.slowSql(hours, limit));
    }
}
