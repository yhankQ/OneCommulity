package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminStaffService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AdminStaffCreateRequest;
import com.onecommunity.property.controller.dto.AdminStaffResetPasswordRequest;
import com.onecommunity.property.controller.dto.AdminStaffResponse;
import com.onecommunity.property.controller.dto.AdminStaffStatusUpdateRequest;
import com.onecommunity.property.controller.dto.AdminStaffUpdateRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.StaffOperationLogResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/staff")
public class AdminStaffController {

    private final AdminStaffService adminStaffService;

    public AdminStaffController(AdminStaffService adminStaffService) {
        this.adminStaffService = adminStaffService;
    }

    @PostMapping
    public ApiResponse<AdminStaffResponse> create(@RequestBody @Valid AdminStaffCreateRequest request) {
        return ApiResponse.ok(adminStaffService.create(request));
    }

    @GetMapping
    public ApiResponse<PagedResponse<AdminStaffResponse>> list(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "keyword", required = false) String keyword) {
        return ApiResponse.ok(adminStaffService.list(page, size, role, status, keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminStaffResponse> getById(@PathVariable("id") Long id) {
        return ApiResponse.ok(adminStaffService.getById(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<AdminStaffResponse> update(@PathVariable("id") Long id,
            @RequestBody @Valid AdminStaffUpdateRequest request) {
        return ApiResponse.ok(adminStaffService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<AdminStaffResponse> updateStatus(@PathVariable("id") Long id,
            @RequestBody @Valid AdminStaffStatusUpdateRequest request) {
        return ApiResponse.ok(adminStaffService.updateStatus(id, request.getStatus()));
    }

    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable("id") Long id,
            @RequestBody @Valid AdminStaffResetPasswordRequest request) {
        adminStaffService.resetPassword(id, request.getNewPassword());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        adminStaffService.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/batch-status")
    public ApiResponse<Void> batchUpdateStatus(@RequestBody List<Long> ids,
            @RequestParam(name = "status") String status) {
        adminStaffService.batchUpdateStatus(ids, status);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{id}/logs")
    public ApiResponse<PagedResponse<StaffOperationLogResponse>> getLogs(
            @PathVariable("id") Long staffId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ApiResponse.ok(adminStaffService.getOperationLogs(staffId, page, size));
    }

    @GetMapping("/logs")
    public ApiResponse<PagedResponse<StaffOperationLogResponse>> getAllLogs(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        return ApiResponse.ok(adminStaffService.getOperationLogs(page, size));
    }

    @GetMapping("/export")
    public ApiResponse<List<AdminStaffResponse>> export(
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "status", required = false) String status) {
        return ApiResponse.ok(adminStaffService.export(role, status));
    }
}
