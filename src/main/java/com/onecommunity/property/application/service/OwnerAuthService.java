package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.OwnerLoginResponse;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerAuthService {

    private static final String OWNER_ROLE = "OWNER";

    private final UserRepository userRepository;
    private final PasswordCodec passwordCodec;
    private final WechatOAuthService wechatOAuthService;
    private final AuthTokenService authTokenService;

    public OwnerAuthService(UserRepository userRepository, PasswordCodec passwordCodec, WechatOAuthService wechatOAuthService,
        AuthTokenService authTokenService) {
        this.userRepository = userRepository;
        this.passwordCodec = passwordCodec;
        this.wechatOAuthService = wechatOAuthService;
        this.authTokenService = authTokenService;
    }

    @Transactional
    public OwnerLoginResponse wechatCodeLogin(String code) {
        String openId = wechatOAuthService.exchangeMiniProgramCodeForOpenId(code);
        UserEntity user = userRepository.findByWechatOpenId(openId).orElse(null);
        if (user == null) {
            OwnerLoginResponse pending = new OwnerLoginResponse();
            pending.setBindRequired(true);
            pending.setWechatOpenId(openId);
            return pending;
        }
        ensureOwner(user);
        return completeLogin(user);
    }

    @Transactional
    public OwnerLoginResponse bindWechatByMobile(String wechatOpenId, String mobile, String password, String name) {
        UserEntity bound = userRepository.findByWechatOpenId(wechatOpenId).orElse(null);
        if (bound != null) {
            ensureOwner(bound);
            return completeLogin(bound);
        }

        // 仅匹配业主账号，避免手机号命中员工或管理员。
        UserEntity user = userRepository.findFirstByMobileAndRoleIn(mobile, List.of(OWNER_ROLE)).orElse(null);
        if (user != null) {
            ensureOwner(user);
            if (!isBlank(user.getWechatOpenId()) && !wechatOpenId.equals(user.getWechatOpenId())) {
                throw new BizException("WECHAT_ALREADY_BOUND_TO_ANOTHER_OPEN_ID", "account already bound to another wechatOpenId");
            }
            if (!isBlank(password) && !isBlank(user.getPasswordHash())
                && !passwordCodec.matches(password, user.getPasswordHash())) {
                throw new BizException("INVALID_CREDENTIALS", "mobile or password is invalid");
            }
            user.setWechatOpenId(wechatOpenId);
            userRepository.save(user);
            return completeLogin(user);
        }

        if (userRepository.existsByWechatOpenId(wechatOpenId)) {
            throw new BizException("WECHAT_OPEN_ID_ALREADY_USED", "wechatOpenId already bound");
        }

        UserEntity entity = new UserEntity();
        entity.setUid("O-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        entity.setRole(OWNER_ROLE);
        entity.setName(isBlank(name) ? ("业主" + mobile.substring(Math.max(0, mobile.length() - 4))) : name.trim());
        entity.setMobile(mobile);
        entity.setStatus("ENABLED");
        entity.setWechatOpenId(wechatOpenId);
        entity.setPasswordHash(isBlank(password) ? null : passwordCodec.hash(password));
        entity.setDeleted(false);
        entity = userRepository.save(entity);
        return completeLogin(entity);
    }

    public OwnerLoginResponse refresh(String refreshToken) {
        AuthTokenService.TokenBundle bundle = authTokenService.refresh(refreshToken, OWNER_ROLE);
        UserEntity user = userRepository.findById(bundle.userId())
            .orElseThrow(() -> new BizException("OWNER_NOT_FOUND", "owner not found"));
        ensureOwner(user);

        OwnerLoginResponse response = new OwnerLoginResponse();
        response.setUserId(user.getId());
        response.setName(user.getName());
        response.setMobile(user.getMobile());
        response.setBuilding(resolvePrimaryBuilding(user.getBuildings()));
        response.setToken(bundle.token());
        response.setRefreshToken(bundle.refreshToken());
        response.setExpiresIn(bundle.expiresIn());
        response.setBindRequired(false);
        response.setWechatOpenId(user.getWechatOpenId());
        response.setBlacklisted(user.isBlacklisted());
        return response;
    }

    private OwnerLoginResponse completeLogin(UserEntity user) {
        ensureOwner(user);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        AuthTokenService.TokenBundle bundle = authTokenService.issue(user.getId(), user.getRole());
        OwnerLoginResponse response = new OwnerLoginResponse();
        response.setUserId(user.getId());
        response.setName(user.getName());
        response.setMobile(user.getMobile());
        response.setBuilding(resolvePrimaryBuilding(user.getBuildings()));
        response.setToken(bundle.token());
        response.setRefreshToken(bundle.refreshToken());
        response.setExpiresIn(bundle.expiresIn());
        response.setBindRequired(false);
        response.setWechatOpenId(user.getWechatOpenId());
        response.setBlacklisted(user.isBlacklisted());
        return response;
    }

    private void ensureOwner(UserEntity user) {
        if (!OWNER_ROLE.equals(user.getRole())) {
            throw new BizException("ROLE_NOT_ALLOWED", "only owner role is allowed");
        }
        if ("DISABLED".equalsIgnoreCase(user.getStatus()) || user.isBlacklisted()) {
            throw new BizException("ACCOUNT_DISABLED", "owner account is disabled");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String resolvePrimaryBuilding(String buildings) {
        if (isBlank(buildings)) {
            return "";
        }
        String[] parts = buildings.split("[,，、\\s]+");
        for (String part : parts) {
            if (!isBlank(part)) {
                return part.trim();
            }
        }
        return "";
    }
}
