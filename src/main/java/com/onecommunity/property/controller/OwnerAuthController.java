package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.OwnerAuthService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AuthRefreshRequest;
import com.onecommunity.property.controller.dto.OwnerLoginResponse;
import com.onecommunity.property.controller.dto.OwnerWechatBindMobileRequest;
import com.onecommunity.property.controller.dto.OwnerWechatCodeLoginRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/owner/auth")
public class OwnerAuthController {

    private final OwnerAuthService ownerAuthService;

    public OwnerAuthController(OwnerAuthService ownerAuthService) {
        this.ownerAuthService = ownerAuthService;
    }

    @PostMapping("/wechat-code-login")
    public ApiResponse<OwnerLoginResponse> wechatCodeLogin(@RequestBody @Valid OwnerWechatCodeLoginRequest request) {
        return ApiResponse.ok(ownerAuthService.wechatCodeLogin(request.getCode()));
    }

    @PostMapping("/wechat-bind-mobile")
    public ApiResponse<OwnerLoginResponse> wechatBindMobile(@RequestBody @Valid OwnerWechatBindMobileRequest request) {
        return ApiResponse.ok(ownerAuthService.bindWechatByMobile(
            request.getWechatOpenId(),
            request.getMobile(),
            request.getPassword(),
            request.getName()
        ));
    }

    @PostMapping("/refresh")
    public ApiResponse<OwnerLoginResponse> refresh(@RequestBody @Valid AuthRefreshRequest request) {
        return ApiResponse.ok(ownerAuthService.refresh(request.getRefreshToken()));
    }
}
