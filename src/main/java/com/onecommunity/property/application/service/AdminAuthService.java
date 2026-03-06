package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.application.service.audit.LoginEventWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.AdminLoginResponse;
import com.onecommunity.property.controller.dto.AdminPasswordLoginRequest;
import com.onecommunity.property.controller.dto.AdminWechatLoginRequest;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.repository.UserRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAuthService {

    private static final List<String> ALLOWED_ADMIN_ROLES = List.of("ADMIN", "MANAGER", "STAFF");

    private final UserRepository userRepository;
    private final PasswordCodec passwordCodec;
    private final WechatOAuthService wechatOAuthService;
    private final AuditService auditService;
    private final AuthTokenService authTokenService;
    private final AdminLoginSecurityService adminLoginSecurityService;

    public AdminAuthService(UserRepository userRepository, PasswordCodec passwordCodec, WechatOAuthService wechatOAuthService,
        AuditService auditService, AuthTokenService authTokenService, AdminLoginSecurityService adminLoginSecurityService) {
        this.userRepository = userRepository;
        this.passwordCodec = passwordCodec;
        this.wechatOAuthService = wechatOAuthService;
        this.auditService = auditService;
        this.authTokenService = authTokenService;
        this.adminLoginSecurityService = adminLoginSecurityService;
    }

    @Transactional
    public AdminLoginResponse passwordLogin(AdminPasswordLoginRequest request, String ipAddress, String geoCityHeader) {
        UserEntity loginUser = userRepository.findFirstByMobileAndRoleIn(request.getMobile(), ALLOWED_ADMIN_ROLES).orElse(null);
        try {
            if (loginUser != null) {
                adminLoginSecurityService.preCheck(loginUser.getMobile(), loginUser.getRole(), ipAddress);
            }
        } catch (BizException ex) {
            recordLoginFailure(request.getMobile(), loginUser == null ? null : loginUser.getRole(), "PASSWORD", ex.getCode(), ipAddress);
            throw ex;
        }
        try {
            UserEntity user = authenticateByMobileAndPassword(request.getMobile(), request.getPassword());
            return completeLogin(user, false, "PASSWORD", ipAddress, geoCityHeader);
        } catch (BizException ex) {
            recordLoginFailure(request.getMobile(), loginUser == null ? null : loginUser.getRole(), "PASSWORD", ex.getCode(), ipAddress);
            throw ex;
        }
    }

    @Transactional
    public AdminLoginResponse wechatLogin(AdminWechatLoginRequest request, String ipAddress, String geoCityHeader) {
        return loginOrBindByWechatOpenId(request.getWechatOpenId(), request.getMobile(), request.getPassword(), "WECHAT",
            ipAddress, geoCityHeader);
    }

    public Map<String, String> wechatAuthorizeUrl(String state) {
        return wechatOAuthService.buildAuthorizeUrl(state);
    }

    @Transactional
    public AdminLoginResponse wechatCodeLogin(String code, String state, String ipAddress, String geoCityHeader) {
        String openId = wechatOAuthService.exchangeCodeForOpenId(code, state);
        return loginOrBindByWechatOpenId(openId, null, null, "WECHAT_CODE", ipAddress, geoCityHeader);
    }

    @Transactional
    public AdminLoginResponse bindWechatByMobile(String wechatOpenId, String mobile, String password, String ipAddress, String geoCityHeader) {
        return loginOrBindByWechatOpenId(wechatOpenId, mobile, password, "WECHAT", ipAddress, geoCityHeader);
    }

    public AdminLoginResponse refresh(String refreshToken) {
        AuthTokenService.TokenBundle bundle = authTokenService.refresh(refreshToken, null);
        UserEntity user = userRepository.findById(bundle.userId())
            .orElseThrow(() -> new BizException("ADMIN_USER_NOT_FOUND", "admin user not found"));
        ensureAdminUser(user);

        AdminLoginResponse response = new AdminLoginResponse();
        response.setUserId(user.getId());
        response.setRole(user.getRole());
        response.setName(user.getName());
        response.setMobile(user.getMobile());
        response.setToken(bundle.token());
        response.setRefreshToken(bundle.refreshToken());
        response.setExpiresIn(bundle.expiresIn());
        response.setWechatBound(!isBlank(user.getWechatOpenId()));
        response.setBindRequired(false);
        response.setWechatOpenId(user.getWechatOpenId());
        return response;
    }

    private AdminLoginResponse loginOrBindByWechatOpenId(
        String wechatOpenId,
        String mobile,
        String password,
        String loginType,
        String ipAddress,
        String geoCityHeader
    ) {
        UserEntity bound = userRepository.findByWechatOpenId(wechatOpenId).orElse(null);
        if (bound != null) {
            ensureAdminUser(bound);
            try {
                adminLoginSecurityService.preCheck(bound.getMobile(), bound.getRole(), ipAddress);
            } catch (BizException ex) {
                recordLoginFailure(bound.getMobile(), bound.getRole(), loginType, ex.getCode(), ipAddress);
                throw ex;
            }
            return completeLogin(bound, true, loginType, ipAddress, geoCityHeader);
        }

        if (isBlank(mobile)) {
            AdminLoginResponse pending = new AdminLoginResponse();
            pending.setWechatBound(false);
            pending.setBindRequired(true);
            pending.setWechatOpenId(wechatOpenId);
            return pending;
        }

        UserEntity user;
        try {
            user = authenticateByMobile(mobile, password);
            adminLoginSecurityService.preCheck(user.getMobile(), user.getRole(), ipAddress);
        } catch (BizException ex) {
            String role = userRepository.findFirstByMobileAndRoleIn(mobile, ALLOWED_ADMIN_ROLES).map(UserEntity::getRole).orElse(null);
            recordLoginFailure(mobile, role, loginType, ex.getCode(), ipAddress);
            throw ex;
        }
        if (!isBlank(user.getWechatOpenId()) && !wechatOpenId.equals(user.getWechatOpenId())) {
            throw new BizException("WECHAT_ALREADY_BOUND_TO_ANOTHER_OPEN_ID", "account already bound to another wechatOpenId");
        }

        if (userRepository.existsByWechatOpenId(wechatOpenId)
            && (user.getWechatOpenId() == null || !wechatOpenId.equals(user.getWechatOpenId()))) {
            throw new BizException("WECHAT_OPEN_ID_ALREADY_USED", "wechatOpenId already bound");
        }

        user.setWechatOpenId(wechatOpenId);
        userRepository.save(user);
        return completeLogin(user, true, loginType, ipAddress, geoCityHeader);
    }

    public Map<String, Object> currentAdmin(Long userId) {
        UserEntity user = userRepository.findById(userId)
            .orElseThrow(() -> new BizException("ADMIN_USER_NOT_FOUND", "admin user not found"));
        ensureAdminUser(user);
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", user.getId());
        payload.put("name", user.getName());
        payload.put("role", user.getRole());
        payload.put("mobile", user.getMobile());
        payload.put("lastLoginAt", user.getLastLoginAt());
        return payload;
    }

    public void logout(Long userId) {
        if (userId == null) {
            return;
        }
        UserEntity user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            ensureAdminUser(user);
            AuditWriteRequest audit = new AuditWriteRequest();
            audit.setModule("AUTH");
            audit.setEventType("LOGOUT");
            audit.setAction("LOGOUT");
            audit.setActorId(user.getId());
            audit.setActorName(user.getName());
            audit.setActorRole(user.getRole());
            audit.setTargetType("USER");
            audit.setTargetId(user.getId());
            audit.setTargetName(user.getName());
            auditService.record(audit);
        }
    }

    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        UserEntity user = userRepository.findById(userId)
            .orElseThrow(() -> new BizException("ADMIN_USER_NOT_FOUND", "admin user not found"));
        ensureAdminUser(user);
        if (isBlank(user.getPasswordHash()) || !passwordCodec.matches(oldPassword, user.getPasswordHash())) {
            throw new BizException("INVALID_OLD_PASSWORD", "old password is invalid");
        }
        if (isBlank(newPassword) || newPassword.trim().length() < 6) {
            throw new BizException("INVALID_NEW_PASSWORD", "new password must be at least 6 characters");
        }
        user.setPasswordHash(passwordCodec.hash(newPassword.trim()));
        userRepository.save(user);

        AuditWriteRequest audit = new AuditWriteRequest();
        audit.setModule("AUTH");
        audit.setEventType("PASSWORD_CHANGE");
        audit.setAction("PASSWORD_CHANGE");
        audit.setActorId(user.getId());
        audit.setActorName(user.getName());
        audit.setActorRole(user.getRole());
        audit.setTargetType("USER");
        audit.setTargetId(user.getId());
        audit.setTargetName(user.getName());
        auditService.record(audit);
    }

    public PagedResponse<Map<String, Object>> loginLogs(int page, int size, String role) {
        Collection<String> roles = isBlank(role) ? null : List.of(role.trim().toUpperCase());
        Page<UserEntity> result = userRepository.findByFilters(roles, null, null,
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "lastLoginAt")));

        List<Map<String, Object>> rows = result.getContent().stream().map(user -> {
            Map<String, Object> row = new HashMap<>();
            row.put("userId", user.getId());
            row.put("name", user.getName());
            row.put("mobile", user.getMobile());
            row.put("role", user.getRole());
            row.put("status", user.getStatus());
            row.put("lastLoginAt", user.getLastLoginAt());
            return row;
        }).toList();

        return PagedResponse.of(rows, page, size, result.getTotalElements());
    }

    @Transactional
    public void recordLoginFailure(String mobile, String roleCode, String loginType, String reason, String ipAddress) {
        LoginEventWriteRequest event = new LoginEventWriteRequest();
        event.setMobile(mobile);
        event.setLoginType(loginType);
        event.setResult("FAIL");
        event.setFailureReason(reason);
        auditService.recordLoginEvent(event);

        AuditWriteRequest audit = new AuditWriteRequest();
        audit.setModule("AUTH");
        audit.setEventType("LOGIN_FAIL");
        audit.setAction("LOGIN");
        audit.setTargetType("USER");
        audit.setTargetName(mobile);
        audit.setResult("FAIL");
        audit.setRiskLevel("MEDIUM");
        audit.setErrorCode(reason);
        audit.setErrorMessage("login failed");
        auditService.record(audit);

        try {
            adminLoginSecurityService.recordFailure(mobile, roleCode, ipAddress);
        } catch (Exception ignored) {
            // do not block auth chain by risk logging failure
        }
    }

    private UserEntity authenticateByMobileAndPassword(String mobile, String password) {
        UserEntity user = userRepository.findFirstByMobileAndRoleIn(mobile, ALLOWED_ADMIN_ROLES)
            .orElseThrow(() -> new BizException("ADMIN_USER_NOT_FOUND", "admin user not found"));
        ensureAdminUser(user);

        if (isBlank(user.getPasswordHash())) {
            throw new BizException("PASSWORD_NOT_SET", "password is not initialized");
        }
        if (!passwordCodec.matches(password, user.getPasswordHash())) {
            throw new BizException("INVALID_CREDENTIALS", "mobile or password is invalid");
        }
        return user;
    }

    private UserEntity authenticateByMobile(String mobile, String password) {
        UserEntity user = userRepository.findFirstByMobileAndRoleIn(mobile, ALLOWED_ADMIN_ROLES)
            .orElseThrow(() -> new BizException("ADMIN_USER_NOT_FOUND", "admin user not found"));
        ensureAdminUser(user);
        if (!isBlank(password)) {
            if (isBlank(user.getPasswordHash()) || !passwordCodec.matches(password, user.getPasswordHash())) {
                throw new BizException("INVALID_CREDENTIALS", "mobile or password is invalid");
            }
        }
        return user;
    }

    private void ensureAdminUser(UserEntity user) {
        if (!ALLOWED_ADMIN_ROLES.contains(user.getRole())) {
            throw new BizException("ROLE_NOT_ALLOWED", "user role is not allowed to login admin");
        }
        if ("DISABLED".equalsIgnoreCase(user.getStatus())) {
            throw new BizException("ACCOUNT_DISABLED", "account is disabled");
        }
    }

    private AdminLoginResponse completeLogin(UserEntity user, boolean wechatBound, String loginType, String ipAddress, String geoCityHeader) {
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        try {
            String geoCity = adminLoginSecurityService.resolveGeoCity(ipAddress, geoCityHeader);
            adminLoginSecurityService.recordSuccess(user.getMobile(), user.getRole(), ipAddress, geoCity);
        } catch (Exception ignored) {
            // do not block login when risk persistence fails
        }

        LoginEventWriteRequest loginEvent = new LoginEventWriteRequest();
        loginEvent.setUserId(user.getId());
        loginEvent.setMobile(user.getMobile());
        loginEvent.setLoginType(loginType);
        loginEvent.setResult("SUCCESS");
        auditService.recordLoginEvent(loginEvent);

        AuditWriteRequest audit = new AuditWriteRequest();
        audit.setModule("AUTH");
        audit.setEventType("LOGIN_SUCCESS");
        audit.setAction("LOGIN");
        audit.setActorId(user.getId());
        audit.setActorName(user.getName());
        audit.setActorRole(user.getRole());
        audit.setTargetType("USER");
        audit.setTargetId(user.getId());
        audit.setTargetName(user.getName());
        auditService.record(audit);

        AdminLoginResponse response = new AdminLoginResponse();
        response.setUserId(user.getId());
        response.setRole(user.getRole());
        response.setName(user.getName());
        response.setMobile(user.getMobile());
        AuthTokenService.TokenBundle bundle = authTokenService.issue(user.getId(), user.getRole());
        response.setToken(bundle.token());
        response.setRefreshToken(bundle.refreshToken());
        response.setExpiresIn(bundle.expiresIn());
        response.setWechatBound(wechatBound || !isBlank(user.getWechatOpenId()));
        response.setBindRequired(false);
        response.setWechatOpenId(user.getWechatOpenId());
        return response;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
