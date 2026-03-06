package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.RevenueOpsService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AdminRevenueContractSaveRequest;
import com.onecommunity.property.controller.dto.AdminRevenueProjectSaveRequest;
import com.onecommunity.property.controller.dto.AdminRevenueReceiptSaveRequest;
import com.onecommunity.property.controller.dto.AdminRevenueResourcePointSaveRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/revenue-ops")
public class AdminRevenueOpsController {

    private final RevenueOpsService revenueOpsService;

    public AdminRevenueOpsController(RevenueOpsService revenueOpsService) {
        this.revenueOpsService = revenueOpsService;
    }

    @GetMapping("/projects")
    public ApiResponse<Object> listProjects(
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "businessType", required = false) String businessType,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "area", required = false) String area,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(revenueOpsService.listProjects(keyword, businessType, status, area, page, size));
    }

    @PostMapping("/projects")
    public ApiResponse<Object> saveProject(@RequestBody AdminRevenueProjectSaveRequest request) {
        return ApiResponse.ok(revenueOpsService.saveProject(
            request.getId(),
            request.getProjectName(),
            request.getBusinessType(),
            request.getBuildingName(),
            request.getAreaName(),
            request.getOwnerUserId(),
            request.getStatus(),
            request.getRemark()
        ));
    }

    @DeleteMapping("/projects/{id}")
    public ApiResponse<Void> deleteProject(@PathVariable("id") Long id) {
        revenueOpsService.deleteProject(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/resource-points")
    public ApiResponse<Object> listResourcePoints(
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "rentableStatus", required = false) String rentableStatus,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(revenueOpsService.listResourcePoints(projectId, keyword, status, rentableStatus, page, size));
    }

    @PostMapping("/resource-points")
    public ApiResponse<Object> saveResourcePoint(@RequestBody AdminRevenueResourcePointSaveRequest request) {
        return ApiResponse.ok(revenueOpsService.saveResourcePoint(
            request.getId(),
            request.getProjectId(),
            request.getPointCode(),
            request.getPointName(),
            request.getLocationText(),
            request.getSpecText(),
            request.getUnitPrice(),
            request.getPricingStrategy(),
            request.getRentableStatus(),
            request.getStatus()
        ));
    }

    @DeleteMapping("/resource-points/{id}")
    public ApiResponse<Void> deleteResourcePoint(@PathVariable("id") Long id) {
        revenueOpsService.deleteResourcePoint(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/contracts")
    public ApiResponse<Object> listContracts(
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "resourcePointId", required = false) Long resourcePointId,
        @RequestParam(name = "businessType", required = false) String businessType,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(revenueOpsService.listContracts(projectId, resourcePointId, businessType, status, keyword, page, size));
    }

    @PostMapping("/contracts")
    public ApiResponse<Object> saveContract(@RequestBody AdminRevenueContractSaveRequest request) {
        return ApiResponse.ok(revenueOpsService.saveContract(
            request.getId(),
            request.getContractNo(),
            request.getPartyName(),
            request.getBusinessType(),
            request.getProjectId(),
            request.getResourcePointId(),
            request.getStartDate(),
            request.getEndDate(),
            request.getBillingCycle(),
            request.getAmountRule(),
            request.getAmountValue(),
            request.getRemark()
        ));
    }

    @PostMapping("/contracts/{id}/activate")
    public ApiResponse<Object> activateContract(@PathVariable("id") Long id) {
        return ApiResponse.ok(revenueOpsService.activateContract(id));
    }

    @PostMapping("/contracts/{id}/terminate")
    public ApiResponse<Object> terminateContract(@PathVariable("id") Long id) {
        return ApiResponse.ok(revenueOpsService.terminateContract(id));
    }

    @GetMapping("/receivables")
    public ApiResponse<Object> listReceivables(
        @RequestParam(name = "contractId", required = false) Long contractId,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "businessType", required = false) String businessType,
        @RequestParam(name = "year", required = false) Integer year,
        @RequestParam(name = "month", required = false) Integer month,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(revenueOpsService.listReceivables(contractId, projectId, businessType, year, month, status, page, size));
    }

    @GetMapping("/receipts")
    public ApiResponse<Object> listReceipts(
        @RequestParam(name = "contractId", required = false) Long contractId,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "businessType", required = false) String businessType,
        @RequestParam(name = "year", required = false) Integer year,
        @RequestParam(name = "month", required = false) Integer month,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(revenueOpsService.listReceipts(contractId, projectId, businessType, year, month, page, size));
    }

    @PostMapping("/receipts")
    public ApiResponse<Object> saveReceipt(@RequestBody AdminRevenueReceiptSaveRequest request) {
        return ApiResponse.ok(revenueOpsService.saveReceipt(
            request.getContractId(),
            request.getReceivableId(),
            request.getPeriodYear(),
            request.getPeriodMonth(),
            request.getReceiptDate(),
            request.getAmount(),
            request.getPayMethod(),
            request.getVoucherNo(),
            request.getRemark()
        ));
    }

    @GetMapping("/stats/overview")
    public ApiResponse<Object> statsOverview(
        @RequestParam("year") int year,
        @RequestParam(name = "month", required = false) Integer month,
        @RequestParam(name = "businessType", required = false) String businessType,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "area", required = false) String area,
        @RequestParam(name = "caliber", required = false) String caliber
    ) {
        return ApiResponse.ok(revenueOpsService.statsOverview(year, month, businessType, projectId, area, caliber));
    }

    @GetMapping("/stats/trend")
    public ApiResponse<Object> statsTrend(
        @RequestParam(name = "granularity", defaultValue = "MONTH") String granularity,
        @RequestParam("year") int year,
        @RequestParam(name = "month", required = false) Integer month,
        @RequestParam(name = "businessType", required = false) String businessType,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "area", required = false) String area,
        @RequestParam(name = "caliber", required = false) String caliber
    ) {
        return ApiResponse.ok(revenueOpsService.statsTrend(granularity, year, month, businessType, projectId, area, caliber));
    }

    @GetMapping("/stats/by-business")
    public ApiResponse<Object> statsByBusiness(
        @RequestParam("year") int year,
        @RequestParam(name = "month", required = false) Integer month,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "area", required = false) String area,
        @RequestParam(name = "caliber", required = false) String caliber
    ) {
        return ApiResponse.ok(revenueOpsService.statsByBusiness(year, month, projectId, area, caliber));
    }

    @GetMapping("/stats/project-ranking")
    public ApiResponse<Object> statsProjectRanking(
        @RequestParam("year") int year,
        @RequestParam(name = "month", required = false) Integer month,
        @RequestParam(name = "businessType", required = false) String businessType,
        @RequestParam(name = "area", required = false) String area,
        @RequestParam(name = "topN", defaultValue = "10") int topN,
        @RequestParam(name = "caliber", required = false) String caliber
    ) {
        return ApiResponse.ok(revenueOpsService.statsProjectRanking(year, month, businessType, area, topN, caliber));
    }
}
