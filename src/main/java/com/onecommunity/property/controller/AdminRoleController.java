package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.RoleService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.RoleCreateRequest;
import com.onecommunity.property.controller.dto.RoleResponse;
import com.onecommunity.property.controller.dto.RoleStatusUpdateRequest;
import com.onecommunity.property.controller.dto.RoleUpdateRequest;
import jakarta.validation.Valid;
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
@RequestMapping({"/api/admin/roles", "/api/admin/roles/", "/api/admin/role", "/api/admin/role/"})
public class AdminRoleController {

    private final RoleService roleService;

    public AdminRoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @PostMapping
    public ApiResponse<RoleResponse> create(@RequestBody @Valid RoleCreateRequest request) {
        return ApiResponse.ok(roleService.create(request));
    }

    @GetMapping
    public ApiResponse<PagedResponse<RoleResponse>> list(
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status) {
        return ApiResponse.ok(roleService.list(page, size, keyword, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<RoleResponse> getById(@PathVariable("id") Long id) {
        return ApiResponse.ok(roleService.getById(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<RoleResponse> update(@PathVariable("id") Long id,
        @RequestBody @Valid RoleUpdateRequest request) {
        return ApiResponse.ok(roleService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<RoleResponse> updateStatus(@PathVariable("id") Long id,
        @RequestBody @Valid RoleStatusUpdateRequest request) {
        return ApiResponse.ok(roleService.updateStatus(id, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        roleService.delete(id);
        return ApiResponse.ok(null);
    }
}
