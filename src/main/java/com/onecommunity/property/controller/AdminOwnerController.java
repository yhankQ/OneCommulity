package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminOwnerService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AdminOwnerCreateRequest;
import com.onecommunity.property.controller.dto.AdminOwnerResponse;
import com.onecommunity.property.controller.dto.AdminOwnerTagUpdateRequest;
import com.onecommunity.property.controller.dto.AdminOwnerUpdateRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/owners")
public class AdminOwnerController {

    private final AdminOwnerService adminOwnerService;

    public AdminOwnerController(AdminOwnerService adminOwnerService) {
        this.adminOwnerService = adminOwnerService;
    }

    @GetMapping
    public ApiResponse<PagedResponse<AdminOwnerResponse>> list(
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "10") int size,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "blacklisted", required = false) Boolean blacklisted,
        @RequestParam(name = "favorite", required = false) Boolean favorite
    ) {
        return ApiResponse.ok(adminOwnerService.list(page, size, status, keyword, blacklisted, favorite));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminOwnerResponse> getById(@PathVariable("id") Long id) {
        return ApiResponse.ok(adminOwnerService.getById(id));
    }

    @PostMapping
    public ApiResponse<AdminOwnerResponse> create(@RequestBody @Valid AdminOwnerCreateRequest request) {
        return ApiResponse.ok(adminOwnerService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AdminOwnerResponse> update(@PathVariable("id") Long id,
        @RequestBody @Valid AdminOwnerUpdateRequest request) {
        return ApiResponse.ok(adminOwnerService.update(id, request));
    }

    @GetMapping("/export")
    public ApiResponse<List<AdminOwnerResponse>> export(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "blacklisted", required = false) Boolean blacklisted,
        @RequestParam(name = "favorite", required = false) Boolean favorite
    ) {
        return ApiResponse.ok(adminOwnerService.export(status, keyword, blacklisted, favorite));
    }

    @PatchMapping("/{id}/tags")
    public ApiResponse<AdminOwnerResponse> updateTags(@PathVariable("id") Long id,
        @RequestBody @Valid AdminOwnerTagUpdateRequest request) {
        return ApiResponse.ok(adminOwnerService.updateTags(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        adminOwnerService.delete(id);
        return ApiResponse.ok(null);
    }
}
