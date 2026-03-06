package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.DepartmentService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.DepartmentCreateRequest;
import com.onecommunity.property.controller.dto.DepartmentResponse;
import com.onecommunity.property.controller.dto.DepartmentStatusUpdateRequest;
import com.onecommunity.property.controller.dto.DepartmentUpdateRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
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
@RequestMapping({
    "/api/admin/departments",
    "/api/admin/departments/",
    "/api/admin/department",
    "/api/admin/department/"
})
public class AdminDepartmentController {

    private final DepartmentService departmentService;

    public AdminDepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    public ApiResponse<DepartmentResponse> create(@RequestBody @Valid DepartmentCreateRequest request) {
        return ApiResponse.ok(departmentService.create(request));
    }

    @GetMapping
    public ApiResponse<PagedResponse<DepartmentResponse>> list(
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "parentId", required = false) Long parentId) {
        return ApiResponse.ok(departmentService.list(page, size, keyword, status, parentId));
    }

    @GetMapping("/{id}")
    public ApiResponse<DepartmentResponse> getById(@PathVariable("id") Long id) {
        return ApiResponse.ok(departmentService.getById(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<DepartmentResponse> update(@PathVariable("id") Long id,
        @RequestBody @Valid DepartmentUpdateRequest request) {
        return ApiResponse.ok(departmentService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<DepartmentResponse> updateStatus(@PathVariable("id") Long id,
        @RequestBody @Valid DepartmentStatusUpdateRequest request) {
        return ApiResponse.ok(departmentService.updateStatus(id, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        departmentService.delete(id);
        return ApiResponse.ok(null);
    }
}
