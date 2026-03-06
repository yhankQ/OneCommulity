package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.WorkOrderRatingService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.WorkOrderEvalTagResponse;
import com.onecommunity.property.controller.dto.WorkOrderEvalTagStatusRequest;
import com.onecommunity.property.controller.dto.WorkOrderEvalTagUpsertRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/work-order-eval-tags")
public class AdminWorkOrderEvalTagController {

    private final WorkOrderRatingService workOrderRatingService;

    public AdminWorkOrderEvalTagController(WorkOrderRatingService workOrderRatingService) {
        this.workOrderRatingService = workOrderRatingService;
    }

    @GetMapping
    public ApiResponse<List<WorkOrderEvalTagResponse>> list(
        @RequestParam(name = "enabledOnly", required = false) Boolean enabledOnly) {
        return ApiResponse.ok(workOrderRatingService.listTags(enabledOnly));
    }

    @PostMapping
    public ApiResponse<WorkOrderEvalTagResponse> create(@RequestBody @Valid WorkOrderEvalTagUpsertRequest request) {
        return ApiResponse.ok(workOrderRatingService.createTag(request));
    }

    @PatchMapping("/{id}")
    public ApiResponse<WorkOrderEvalTagResponse> update(@PathVariable("id") Long id,
        @RequestBody @Valid WorkOrderEvalTagUpsertRequest request) {
        return ApiResponse.ok(workOrderRatingService.updateTag(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<WorkOrderEvalTagResponse> updateStatus(@PathVariable("id") Long id,
        @RequestBody @Valid WorkOrderEvalTagStatusRequest request) {
        return ApiResponse.ok(workOrderRatingService.updateTagStatus(id, request.getEnabled()));
    }
}
