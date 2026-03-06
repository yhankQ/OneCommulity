package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.AdminAuthService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AdminChangePasswordRequest;
import com.onecommunity.property.controller.dto.AdminLoginResponse;
import com.onecommunity.property.controller.dto.AdminPasswordLoginRequest;
import com.onecommunity.property.controller.dto.AuthRefreshRequest;
import com.onecommunity.property.controller.dto.AdminWechatBindMobileRequest;
import com.onecommunity.property.controller.dto.AdminWechatCodeLoginRequest;
import com.onecommunity.property.controller.dto.AdminWechatLoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    public AdminAuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @PostMapping("/password-login")
    public ApiResponse<AdminLoginResponse> passwordLogin(@RequestBody @Valid AdminPasswordLoginRequest request) {
        return ApiResponse.ok(adminAuthService.passwordLogin(request, clientIp(), geoCity()));
    }

    @PostMapping("/wechat-login")
    public ApiResponse<AdminLoginResponse> wechatLogin(@RequestBody @Valid AdminWechatLoginRequest request) {
        return ApiResponse.ok(adminAuthService.wechatLogin(request, clientIp(), geoCity()));
    }

    @GetMapping("/wechat-authorize-url")
    public ApiResponse<Map<String, String>> wechatAuthorizeUrl(
        @RequestParam(name = "state", required = false) String state) {
        return ApiResponse.ok(adminAuthService.wechatAuthorizeUrl(state));
    }

    @PostMapping("/wechat-code-login")
    public ApiResponse<AdminLoginResponse> wechatCodeLogin(@RequestBody @Valid AdminWechatCodeLoginRequest request) {
        return ApiResponse.ok(adminAuthService.wechatCodeLogin(request.getCode(), request.getState(), clientIp(), geoCity()));
    }

    @PostMapping("/wechat-bind-mobile")
    public ApiResponse<AdminLoginResponse> wechatBindMobile(@RequestBody @Valid AdminWechatBindMobileRequest request) {
        return ApiResponse.ok(adminAuthService.bindWechatByMobile(request.getWechatOpenId(), request.getMobile(),
            request.getPassword(), clientIp(), geoCity()));
    }

    @PostMapping("/refresh")
    public ApiResponse<AdminLoginResponse> refresh(@RequestBody @Valid AuthRefreshRequest request) {
        return ApiResponse.ok(adminAuthService.refresh(request.getRefreshToken()));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(@RequestParam(name = "userId") Long userId) {
        return ApiResponse.ok(adminAuthService.currentAdmin(userId));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestParam(name = "userId") Long userId) {
        adminAuthService.logout(userId);
        return ApiResponse.ok(null);
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@RequestBody @Valid AdminChangePasswordRequest request) {
        adminAuthService.changePassword(request.getUserId(), request.getOldPassword(), request.getNewPassword());
        return ApiResponse.ok(null);
    }

    @GetMapping("/login-logs")
    public ApiResponse<?> loginLogs(@RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size,
        @RequestParam(name = "role", required = false) String role) {
        return ApiResponse.ok(adminAuthService.loginLogs(page, size, role));
    }

    private String clientIp() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String xff = trim(request.getHeader("X-Forwarded-For"));
        if (xff != null && xff.contains(",")) {
            return xff.split(",")[0].trim();
        }
        if (xff != null) {
            return xff;
        }
        return trim(request.getRemoteAddr());
    }

    private String geoCity() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        return trim(request.getHeader("X-Geo-City"));
    }

    private HttpServletRequest currentRequest() {
        var attrs = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof org.springframework.web.context.request.ServletRequestAttributes servletAttrs)) {
            return null;
        }
        return servletAttrs.getRequest();
    }

    private static String trim(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
