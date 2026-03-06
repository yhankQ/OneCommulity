package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AdminStaffCreateRequest;
import com.onecommunity.property.controller.dto.AdminStaffResponse;
import com.onecommunity.property.controller.dto.AdminStaffUpdateRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.StaffOperationLogResponse;
import com.onecommunity.property.domain.entity.StaffOperationLogEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.repository.StaffOperationLogRepository;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.RoleRepository;
import com.onecommunity.property.repository.DepartmentRepository;
import com.onecommunity.property.domain.entity.RoleEntity;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminStaffService {

    private static final List<String> DEFAULT_STAFF_ROLES = List.of("ADMIN", "MANAGER", "STAFF");
    private static final List<String> ALLOWED_STAFF_STATUS = List.of("ENABLED", "DISABLED");
    private static final String SUPER_ADMIN_ROLE = "ADMIN";
    private static final Long DEFAULT_OPERATOR_ID = 1L;
    private static final String DEFAULT_OPERATOR_NAME = "System";

    private final UserRepository userRepository;
    private final PasswordCodec passwordCodec;
    private final StaffOperationLogRepository logRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;
    private final AuditContextResolver auditContextResolver;

    public AdminStaffService(UserRepository userRepository, PasswordCodec passwordCodec,
            StaffOperationLogRepository logRepository, RoleRepository roleRepository, DepartmentRepository departmentRepository,
            AuditService auditService, AuditContextResolver auditContextResolver) {
        this.userRepository = userRepository;
        this.passwordCodec = passwordCodec;
        this.logRepository = logRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
        this.auditContextResolver = auditContextResolver;
    }

    @Transactional
    public AdminStaffResponse create(AdminStaffCreateRequest request) {
        String role = normalize(request.getRole());
        validateRole(role);
        if (userRepository.existsByMobileAndRoleIn(request.getMobile(), resolveRoles(null))) {
            throw new BizException("STAFF_ALREADY_EXISTS", "staff account already exists with this mobile");
        }
        if (!isBlank(request.getWechatOpenId()) && userRepository.existsByWechatOpenId(request.getWechatOpenId())) {
            throw new BizException("WECHAT_OPEN_ID_ALREADY_USED", "wechatOpenId already bound");
        }

        UserEntity entity = new UserEntity();
        entity.setUid("U-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        entity.setRole(role);
        entity.setName(request.getName());
        entity.setMobile(request.getMobile());
        entity.setStatus("ENABLED");
        entity.setPasswordHash(passwordCodec.hash(request.getPassword()));
        entity.setWechatOpenId(isBlank(request.getWechatOpenId()) ? null : request.getWechatOpenId());
        validateDepartment(request.getDepartment());
        entity.setDepartment(request.getDepartment());
        entity.setBuildings(request.getBuildings());
        entity.setDeleted(false);
        entity = userRepository.save(entity);

        logOperation(entity.getId(), "CREATE", "\u521b\u5efa\u5458\u5de5: " + entity.getName());
        return toResponse(entity);
    }

    public PagedResponse<AdminStaffResponse> list(int page, int size, String role, String status, String keyword) {
        Collection<String> roles = resolveRoles(role);
        Page<UserEntity> result = userRepository.findByFilters(roles, status, keyword,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<AdminStaffResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    public AdminStaffResponse getById(Long id) {
        UserEntity entity = findStaff(id);
        return toResponse(entity);
    }

    @Transactional
    public AdminStaffResponse update(Long id, AdminStaffUpdateRequest request) {
        UserEntity entity = findStaff(id);

        String oldInfo = String.format("%s(%s)", entity.getName(), entity.getMobile());

        entity.setName(request.getName());
        entity.setMobile(request.getMobile());
        entity.setRole(normalize(request.getRole()));
        validateRole(entity.getRole());
        validateDepartment(request.getDepartment());
        entity.setDepartment(request.getDepartment());
        entity.setBuildings(request.getBuildings());

        entity = userRepository.save(entity);

        String newInfo = String.format("%s(%s)", entity.getName(), entity.getMobile());
        logOperation(id, "UPDATE", String.format("\u66f4\u65b0\u5458\u5de5\u4fe1\u606f: %s -> %s", oldInfo, newInfo));

        return toResponse(entity);
    }

    @Transactional
    public AdminStaffResponse updateStatus(Long staffId, String status) {
        String normalizedStatus = normalize(status);
        if (!ALLOWED_STAFF_STATUS.contains(normalizedStatus)) {
            throw new BizException("INVALID_STATUS", "status must be ENABLED/DISABLED");
        }

        UserEntity user = findStaff(staffId);
        assertNotSuperAdmin(user);
        String oldStatus = user.getStatus();
        user.setStatus(normalizedStatus);
        user = userRepository.save(user);

        logOperation(staffId, "STATUS_CHANGE", String.format("\u72b6\u6001\u53d8\u66f4: %s -> %s", oldStatus, normalizedStatus));
        return toResponse(user);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        UserEntity entity = findStaff(id);
        entity.setPasswordHash(passwordCodec.hash(newPassword));
        userRepository.save(entity);

        logOperation(id, "RESET_PASSWORD", "\u91cd\u7f6e\u5bc6\u7801");
    }

    @Transactional
    public void delete(Long id) {
        UserEntity entity = findStaff(id);
        assertNotSuperAdmin(entity);
        entity.setDeleted(true);
        userRepository.save(entity);

        logOperation(id, "DELETE", "\u5220\u9664\u5458\u5de5");
    }

    @Transactional
    public void batchUpdateStatus(List<Long> ids, String status) {
        String normalizedStatus = normalize(status);
        if (!ALLOWED_STAFF_STATUS.contains(normalizedStatus)) {
            throw new BizException("INVALID_STATUS", "status must be ENABLED/DISABLED");
        }

        for (Long id : ids) {
            UserEntity entity = findStaff(id);
            assertNotSuperAdmin(entity);
            entity.setStatus(normalizedStatus);
            userRepository.save(entity);

            logOperation(id, "BATCH_STATUS_CHANGE", String.format("\u6279\u91cf\u72b6\u6001\u53d8\u66f4: %s", normalizedStatus));
        }
    }

    public PagedResponse<StaffOperationLogResponse> getOperationLogs(Long staffId, int page, int size) {
        Page<StaffOperationLogEntity> result = logRepository.findByStaffIdOrderByCreatedAtDesc(staffId,
                PageRequest.of(page, size));

        List<StaffOperationLogResponse> content = result.getContent().stream()
                .map(this::toLogResponse)
                .toList();

        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    public PagedResponse<StaffOperationLogResponse> getOperationLogs(int page, int size) {
        Page<StaffOperationLogEntity> result = logRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));

        List<StaffOperationLogResponse> content = result.getContent().stream()
                .map(this::toLogResponse)
                .toList();

        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    public List<AdminStaffResponse> export(String role, String status) {
        Collection<String> roles = resolveRoles(role);
        List<UserEntity> users;

        if (!isBlank(status)) {
            String normalizedStatus = normalize(status);
            users = userRepository.findByRoleInAndStatusOrderByCreatedAtDesc(roles, normalizedStatus);
        } else {
            users = userRepository.findByRoleInOrderByCreatedAtDesc(roles);
        }

        List<AdminStaffResponse> result = users.stream().map(this::toResponse).toList();
        AuditWriteRequest audit = new AuditWriteRequest();
        audit.setModule("STAFF");
        audit.setEventType("EXPORT");
        audit.setAction("EXPORT");
        audit.setActorId(resolveActorId());
        audit.setActorName(resolveActorName());
        audit.setActorRole(resolveActorRole());
        audit.setTargetType("USER");
        audit.setTargetName("STAFF_LIST");
        audit.setExtraJson("{\"impactCount\":" + result.size() + "}");
        auditService.record(audit);
        return result;
    }

    private UserEntity findStaff(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new BizException("STAFF_NOT_FOUND", "staff not found"));
        if (!roleRepository.existsByRoleCodeAndDeletedFalse(user.getRole())) {
            throw new BizException("ROLE_NOT_ALLOWED", "target user is not property staff");
        }
        if (user.isDeleted()) {
            throw new BizException("STAFF_DELETED", "staff has been deleted");
        }
        return user;
    }

    private List<String> resolveRoles(String role) {
        if (isBlank(role)) {
            List<String> roleCodes = roleRepository.findByDeletedFalse().stream()
                .map(RoleEntity::getRoleCode)
                .toList();
            return roleCodes.isEmpty() ? DEFAULT_STAFF_ROLES : roleCodes;
        }
        String normalizedRole = normalize(role);
        if (roleRepository.findByRoleCodeAndDeletedFalse(normalizedRole).isEmpty()) {
            throw new BizException("INVALID_ROLE", "role not found");
        }
        return List.of(normalizedRole);
    }

    private void validateRole(String roleCode) {
        if (!roleRepository.findByRoleCodeAndDeletedFalse(roleCode).map(r -> "ENABLED".equals(r.getStatus())).orElse(false)) {
            throw new BizException("ROLE_NOT_FOUND", "role not found or disabled");
        }
    }

    private void validateDepartment(String departmentName) {
        if (isBlank(departmentName)) {
            return;
        }
        boolean enabled = departmentRepository.findByDeptNameAndDeletedFalse(departmentName.trim())
            .map(d -> "ENABLED".equals(d.getStatus()))
            .orElse(false);
        if (!enabled) {
            throw new BizException("DEPARTMENT_NOT_FOUND", "department not found or disabled");
        }
    }

    private void logOperation(Long staffId, String operationType, String detail) {
        try {
            Long actorId = resolveActorId();
            String actorName = resolveActorName();
            String actorRole = resolveActorRole();
            StaffOperationLogEntity log = new StaffOperationLogEntity();
            log.setStaffId(staffId);
            log.setOperatorId(actorId);
            log.setOperatorName(actorName);
            log.setOperationType(operationType);
            log.setOperationDetail(detail);
            log.setIpAddress(auditContextResolver.ipAddress());
            log.setUserAgent(auditContextResolver.userAgent());
            logRepository.save(log);

            AuditWriteRequest audit = new AuditWriteRequest();
            audit.setModule("STAFF");
            audit.setEventType(operationType);
            audit.setAction(operationType);
            audit.setActorId(actorId);
            audit.setActorName(actorName);
            audit.setActorRole(actorRole);
            audit.setTargetType("USER");
            audit.setTargetId(staffId);
            audit.setTargetName(detail);
            audit.setExtraJson("{\"impactCount\":1}");
            auditService.record(audit);
        } catch (Exception ignored) {
        }
    }

    private AdminStaffResponse toResponse(UserEntity entity) {
        AdminStaffResponse response = new AdminStaffResponse();
        response.setId(entity.getId());
        response.setUid(entity.getUid());
        response.setRole(entity.getRole());
        response.setName(entity.getName());
        response.setMobile(entity.getMobile());
        response.setStatus(entity.getStatus());
        response.setWechatBound(!isBlank(entity.getWechatOpenId()));
        response.setLastLoginAt(entity.getLastLoginAt());
        response.setCreatedAt(entity.getCreatedAt());
        response.setDepartment(entity.getDepartment());
        response.setBuildings(entity.getBuildings());
        return response;
    }

    private StaffOperationLogResponse toLogResponse(StaffOperationLogEntity entity) {
        StaffOperationLogResponse response = new StaffOperationLogResponse();
        response.setId(entity.getId());
        response.setStaffId(entity.getStaffId());
        response.setOperatorId(entity.getOperatorId());
        response.setOperatorName(entity.getOperatorName());
        response.setOperationType(entity.getOperationType());
        response.setOperationDetail(entity.getOperationDetail());
        response.setIpAddress(entity.getIpAddress());
        response.setUserAgent(entity.getUserAgent());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private Long resolveActorId() {
        String header = readHeader("X-Operator-Id");
        if (header != null) {
            try {
                long parsed = Long.parseLong(header.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return DEFAULT_OPERATOR_ID;
    }

    private String resolveActorName() {
        String header = readHeader("X-Operator-Name");
        if (isBlank(header)) {
            return DEFAULT_OPERATOR_NAME;
        }
        try {
            return URLDecoder.decode(header.trim(), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            return header.trim();
        }
    }

    private String resolveActorRole() {
        String header = readHeader("X-Operator-Role");
        return isBlank(header) ? "ADMIN" : header.trim().toUpperCase();
    }

    private String readHeader(String name) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null || attrs.getRequest() == null) {
            return null;
        }
        String value = attrs.getRequest().getHeader(name);
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private static String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void assertNotSuperAdmin(UserEntity user) {
        if (SUPER_ADMIN_ROLE.equalsIgnoreCase(user.getRole())) {
            throw new BizException("SUPER_ADMIN_PROTECTED", "\u8d85\u7ea7\u7ba1\u7406\u5458\u4e0d\u53ef\u5220\u9664\u6216\u7981\u7528");
        }
    }
}


