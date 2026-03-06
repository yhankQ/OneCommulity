package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.domain.entity.AdminIpWhitelistEntity;
import com.onecommunity.property.domain.entity.AdminLoginLockEntity;
import com.onecommunity.property.domain.entity.AdminSecurityPolicyEntity;
import com.onecommunity.property.repository.AdminIpWhitelistRepository;
import com.onecommunity.property.repository.AdminLoginLockRepository;
import com.onecommunity.property.repository.AdminSecurityPolicyRepository;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminLoginSecurityService {
    private static final String SUPER_ADMIN_ROLE = "ADMIN";

    private final AdminSecurityPolicyRepository adminSecurityPolicyRepository;
    private final AdminIpWhitelistRepository adminIpWhitelistRepository;
    private final AdminLoginLockRepository adminLoginLockRepository;
    private final SystemConfigService systemConfigService;
    private final AuditRiskService auditRiskService;

    public AdminLoginSecurityService(
        AdminSecurityPolicyRepository adminSecurityPolicyRepository,
        AdminIpWhitelistRepository adminIpWhitelistRepository,
        AdminLoginLockRepository adminLoginLockRepository,
        SystemConfigService systemConfigService,
        AuditRiskService auditRiskService
    ) {
        this.adminSecurityPolicyRepository = adminSecurityPolicyRepository;
        this.adminIpWhitelistRepository = adminIpWhitelistRepository;
        this.adminLoginLockRepository = adminLoginLockRepository;
        this.systemConfigService = systemConfigService;
        this.auditRiskService = auditRiskService;
    }

    public void preCheck(String mobile, String roleCode, String ipAddress) {
        if (mobile == null || mobile.isBlank() || roleCode == null || roleCode.isBlank()) {
            return;
        }
        String role = roleCode.trim().toUpperCase(Locale.ROOT);
        if (isSuperAdmin(role)) {
            return;
        }
        AdminLoginLockEntity lock = adminLoginLockRepository.findByMobileAndRoleCode(mobile.trim(), role).orElse(null);
        if (lock != null && lock.getLockedUntil() != null && lock.getLockedUntil().isAfter(Instant.now())) {
            throw new BizException("ADMIN_LOGIN_LOCKED", "登录失败次数过多，请稍后再试");
        }

        if (isIpWhitelistCheckEnabled() && isWhitelistEnabled(role) && !matchWhitelist(role, ipAddress)) {
            throw new BizException("ADMIN_IP_NOT_ALLOWED", "当前IP不在后台白名单内");
        }
    }

    @Transactional
    public void recordFailure(String mobile, String roleCode, String ipAddress) {
        if (mobile == null || mobile.isBlank() || roleCode == null || roleCode.isBlank()) {
            return;
        }
        String role = roleCode.trim().toUpperCase(Locale.ROOT);
        if (isSuperAdmin(role)) {
            return;
        }
        AdminLoginLockEntity lock = adminLoginLockRepository.findByMobileAndRoleCode(mobile.trim(), role)
            .orElseGet(AdminLoginLockEntity::new);
        if (lock.getId() == null) {
            lock.setMobile(mobile.trim());
            lock.setRoleCode(role);
        }
        int threshold = (int) systemConfigService.getLong("admin.login.fail_threshold", 5);
        int lockMinutes = (int) systemConfigService.getLong("admin.login.lock_minutes", 15);
        lock.setFailCount(lock.getFailCount() + 1);
        lock.setLastFailAt(Instant.now());
        lock.setLastFailIp(ipAddress);
        if (lock.getFailCount() >= threshold) {
            lock.setLockedUntil(Instant.now().plusSeconds(Math.max(lockMinutes, 1) * 60L));
            auditRiskService.createAlert("ADMIN_LOGIN_LOCKED", "HIGH", null, "后台账号触发登录锁定");
        }
        lock.setUpdatedAt(Instant.now());
        adminLoginLockRepository.save(lock);
    }

    @Transactional
    public void recordSuccess(String mobile, String roleCode, String ipAddress, String geoCity) {
        if (mobile == null || mobile.isBlank() || roleCode == null || roleCode.isBlank()) {
            return;
        }
        String role = roleCode.trim().toUpperCase(Locale.ROOT);
        if (isSuperAdmin(role)) {
            return;
        }
        AdminLoginLockEntity lock = adminLoginLockRepository.findByMobileAndRoleCode(mobile.trim(), role)
            .orElseGet(AdminLoginLockEntity::new);
        if (lock.getId() == null) {
            lock.setMobile(mobile.trim());
            lock.setRoleCode(role);
        }
        String oldIp = lock.getLastSuccessIp();
        String oldCity = lock.getLastSuccessCity();
        lock.setFailCount(0);
        lock.setLockedUntil(null);
        lock.setLastSuccessAt(Instant.now());
        lock.setLastSuccessIp(ipAddress);
        lock.setLastSuccessCity(geoCity);
        lock.setUpdatedAt(Instant.now());
        adminLoginLockRepository.save(lock);

        if (isAbnormalLocation(oldIp, oldCity, ipAddress, geoCity)) {
            auditRiskService.createAlert("ADMIN_LOGIN_LOCATION_ANOMALY", "MEDIUM", null, "后台账号检测到异地登录");
        }
    }

    public String resolveGeoCity(String ipAddress, String headerGeoCity) {
        if (headerGeoCity != null && !headerGeoCity.isBlank()) {
            return headerGeoCity.trim();
        }
        return ipSegment(ipAddress);
    }

    private boolean isWhitelistEnabled(String roleCode) {
        List<String> configRoles = systemConfigService.getStringList("admin.security.whitelist_roles", List.of("ADMIN"))
            .stream().map(v -> v == null ? "" : v.trim().toUpperCase(Locale.ROOT)).toList();
        if (configRoles.contains(roleCode)) {
            return true;
        }
        return adminSecurityPolicyRepository.findByRoleCode(roleCode)
            .map(policy -> policy.isEnabled() && policy.isWhitelistEnabled())
            .orElse(false);
    }

    private boolean isSuperAdmin(String roleCode) {
        return SUPER_ADMIN_ROLE.equalsIgnoreCase(roleCode);
    }

    private boolean isIpWhitelistCheckEnabled() {
        return systemConfigService.getLong("admin.security.ip_whitelist_enabled", 0L) == 1L;
    }

    private boolean matchWhitelist(String roleCode, String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return false;
        }
        List<AdminIpWhitelistEntity> rows = adminIpWhitelistRepository.findByRoleCodeAndEnabledTrueOrderByCreatedAtDesc(roleCode);
        if (rows.isEmpty()) {
            return false;
        }
        for (AdminIpWhitelistEntity row : rows) {
            String pattern = row.getIpPattern();
            if (pattern == null || pattern.isBlank()) {
                continue;
            }
            String trimmed = pattern.trim();
            if ("*".equals(trimmed) || trimmed.equals(ipAddress)) {
                return true;
            }
            if (trimmed.endsWith(".*")) {
                String prefix = trimmed.substring(0, trimmed.length() - 1);
                if (ipAddress.startsWith(prefix)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isAbnormalLocation(String oldIp, String oldCity, String newIp, String newCity) {
        if ((oldIp == null || oldIp.isBlank()) && (oldCity == null || oldCity.isBlank())) {
            return false;
        }
        if (newIp == null || newIp.isBlank()) {
            return false;
        }
        String oldSeg = ipSegment(oldIp);
        String newSeg = ipSegment(newIp);
        if (oldCity != null && !oldCity.isBlank() && newCity != null && !newCity.isBlank()) {
            return !oldCity.equalsIgnoreCase(newCity);
        }
        return oldSeg != null && newSeg != null && !oldSeg.equals(newSeg);
    }

    private String ipSegment(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        String[] parts = ip.trim().split("\\.");
        if (parts.length != 4) {
            return ip.trim();
        }
        return parts[0] + "." + parts[1] + "." + parts[2] + ".0/24";
    }
}
