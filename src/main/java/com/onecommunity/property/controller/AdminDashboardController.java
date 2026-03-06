package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminDashboardService;
import com.onecommunity.property.common.ApiResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "communityId", required = false) Long communityId,
        @RequestParam(name = "buildingId", required = false) Long buildingId,
        @RequestParam(name = "buildingName", required = false) String buildingName,
        @RequestParam(name = "teamId", required = false) Long teamId,
        @RequestParam(name = "staffId", required = false) Long staffId,
        @RequestParam(name = "staffName", required = false) String staffName,
        @RequestParam(name = "category", required = false) String category,
        @RequestParam(name = "urgency", required = false) String urgency
    ) {
        return ApiResponse.ok(adminDashboardService.overview(from, to, buildingId, buildingName, staffId, staffName, category, urgency));
    }

    @GetMapping("/efficiency")
    public ApiResponse<Map<String, Object>> efficiency(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "communityId", required = false) Long communityId,
        @RequestParam(name = "buildingId", required = false) Long buildingId,
        @RequestParam(name = "buildingName", required = false) String buildingName,
        @RequestParam(name = "teamId", required = false) Long teamId,
        @RequestParam(name = "staffId", required = false) Long staffId,
        @RequestParam(name = "staffName", required = false) String staffName,
        @RequestParam(name = "category", required = false) String category
    ) {
        return ApiResponse.ok(adminDashboardService.efficiency(from, to, buildingId, buildingName, staffId, staffName, category));
    }

    @GetMapping("/quality")
    public ApiResponse<Map<String, Object>> quality(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "communityId", required = false) Long communityId,
        @RequestParam(name = "buildingId", required = false) Long buildingId,
        @RequestParam(name = "buildingName", required = false) String buildingName,
        @RequestParam(name = "teamId", required = false) Long teamId,
        @RequestParam(name = "staffId", required = false) Long staffId,
        @RequestParam(name = "staffName", required = false) String staffName,
        @RequestParam(name = "category", required = false) String category
    ) {
        return ApiResponse.ok(adminDashboardService.quality(from, to, buildingId, buildingName, staffId, staffName, category));
    }

    @GetMapping("/owner-engagement")
    public ApiResponse<Map<String, Object>> ownerEngagement(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "urgency", required = false) String urgency
    ) {
        return ApiResponse.ok(adminDashboardService.ownerEngagement(from, to, urgency));
    }

    @GetMapping("/delivery")
    public ApiResponse<Map<String, Object>> delivery(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "buildingId", required = false) Long buildingId,
        @RequestParam(name = "buildingName", required = false) String buildingName
    ) {
        return ApiResponse.ok(adminDashboardService.delivery(from, to, buildingId, buildingName));
    }

    @GetMapping("/risk")
    public ApiResponse<Map<String, Object>> risk(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "granularity", required = false) String granularity
    ) {
        return ApiResponse.ok(adminDashboardService.risk(from, to, granularity));
    }

    @GetMapping("/staff-benchmark")
    public ApiResponse<List<Map<String, Object>>> staffBenchmark(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "communityId", required = false) Long communityId,
        @RequestParam(name = "buildingId", required = false) Long buildingId,
        @RequestParam(name = "buildingName", required = false) String buildingName,
        @RequestParam(name = "teamId", required = false) Long teamId,
        @RequestParam(name = "staffId", required = false) Long staffId,
        @RequestParam(name = "staffName", required = false) String staffName,
        @RequestParam(name = "category", required = false) String category
    ) {
        return ApiResponse.ok(adminDashboardService.staffBenchmark(from, to, buildingId, buildingName, staffId, staffName, category));
    }

    @GetMapping("/funnel")
    public ApiResponse<Map<String, Object>> funnel(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to,
        @RequestParam(name = "communityId", required = false) Long communityId,
        @RequestParam(name = "buildingId", required = false) Long buildingId,
        @RequestParam(name = "buildingName", required = false) String buildingName,
        @RequestParam(name = "teamId", required = false) Long teamId,
        @RequestParam(name = "staffId", required = false) Long staffId,
        @RequestParam(name = "staffName", required = false) String staffName,
        @RequestParam(name = "category", required = false) String category,
        @RequestParam(name = "urgency", required = false) String urgency
    ) {
        return ApiResponse.ok(adminDashboardService.funnel(from, to, buildingId, buildingName, staffId, staffName, category, urgency));
    }
}
