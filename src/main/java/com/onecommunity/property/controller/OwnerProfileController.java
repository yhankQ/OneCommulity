package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.OwnerProfileService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.OwnerProfileResponse;
import com.onecommunity.property.controller.dto.OwnerProfileUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner/profile")
public class OwnerProfileController {

    private final OwnerProfileService ownerProfileService;

    public OwnerProfileController(OwnerProfileService ownerProfileService) {
        this.ownerProfileService = ownerProfileService;
    }

    @GetMapping
    public ApiResponse<OwnerProfileResponse> getProfile(@RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(ownerProfileService.getProfile(ownerId));
    }

    @PutMapping
    public ApiResponse<OwnerProfileResponse> updateProfile(@RequestBody @Valid OwnerProfileUpdateRequest request) {
        return ApiResponse.ok(ownerProfileService.updateProfile(request));
    }

    @DeleteMapping
    public ApiResponse<Void> cancel(@RequestParam("ownerId") Long ownerId) {
        ownerProfileService.cancelOwner(ownerId);
        return ApiResponse.ok(null);
    }
}
