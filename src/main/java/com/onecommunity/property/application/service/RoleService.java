package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.RoleCreateRequest;
import com.onecommunity.property.controller.dto.RoleResponse;
import com.onecommunity.property.controller.dto.RoleUpdateRequest;
import com.onecommunity.property.domain.entity.RoleEntity;
import com.onecommunity.property.repository.RoleRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleService {

    private static final List<String> ALLOWED_STATUS = List.of("ENABLED", "DISABLED");

    private final RoleRepository roleRepository;
    private final AuditService auditService;
    private final OperatorContextResolver operatorContextResolver;

    public RoleService(RoleRepository roleRepository, AuditService auditService,
        OperatorContextResolver operatorContextResolver) {
        this.roleRepository = roleRepository;
        this.auditService = auditService;
        this.operatorContextResolver = operatorContextResolver;
    }

    @Transactional
    public RoleResponse create(RoleCreateRequest request) {
        String roleCode = request.getRoleCode().trim().toUpperCase();
        String roleName = request.getRoleName().trim();
        if (roleRepository.existsByRoleCodeAndDeletedFalse(roleCode)) {
            throw new BizException("ROLE_CODE_EXISTS", "role code already exists");
        }
        if (roleRepository.existsByRoleNameAndDeletedFalse(roleName)) {
            throw new BizException("ROLE_NAME_EXISTS", "role name already exists");
        }

        RoleEntity entity = new RoleEntity();
        entity.setRoleCode(roleCode);
        entity.setRoleName(roleName);
        entity.setStatus(normalizeStatus(request.getStatus(), "ENABLED"));
        entity.setDataScope(request.getDataScope());
        entity.setRemark(request.getRemark());
        entity.setSystem(false);
        RoleResponse response = toResponse(roleRepository.save(entity));
        writeAudit("CREATE", entity.getId(), entity.getRoleName(), null, entity.getRoleName());
        return response;
    }

    public PagedResponse<RoleResponse> list(int page, int size, String keyword, String status) {
        Page<RoleEntity> result = roleRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));
            if (!isBlank(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("roleCode")), like), cb.like(cb.lower(root.get("roleName")), like)));
            }
            if (!isBlank(status)) {
                predicates.add(cb.equal(root.get("status"), normalizeStatus(status, null)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        }, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "roleCode")));

        List<RoleResponse> content = result.getContent().stream().map(this::toResponse).toList();
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    public RoleResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public RoleResponse update(Long id, RoleUpdateRequest request) {
        RoleEntity entity = findById(id);
        String roleName = request.getRoleName().trim();
        if (!entity.getRoleName().equals(roleName) && roleRepository.existsByRoleNameAndDeletedFalse(roleName)) {
            throw new BizException("ROLE_NAME_EXISTS", "role name already exists");
        }
        entity.setRoleName(roleName);
        entity.setDataScope(request.getDataScope());
        entity.setRemark(request.getRemark());
        String before = entity.getRoleName();
        RoleResponse response = toResponse(roleRepository.save(entity));
        writeAudit("UPDATE", entity.getId(), entity.getRoleName(), before, entity.getRoleName());
        return response;
    }

    @Transactional
    public RoleResponse updateStatus(Long id, String status) {
        RoleEntity entity = findById(id);
        entity.setStatus(normalizeStatus(status, null));
        String before = entity.getStatus();
        RoleResponse response = toResponse(roleRepository.save(entity));
        writeAudit("STATUS_CHANGE", entity.getId(), entity.getRoleName(), before, entity.getStatus());
        return response;
    }

    @Transactional
    public void delete(Long id) {
        RoleEntity entity = findById(id);
        if (entity.isSystem()) {
            throw new BizException("ROLE_DELETE_FORBIDDEN", "system role cannot be deleted");
        }
        entity.setDeleted(true);
        roleRepository.save(entity);
        writeAudit("DELETE", entity.getId(), entity.getRoleName(), entity.getRoleName(), null);
    }

    private void writeAudit(String action, Long roleId, String roleName, String before, String after) {
        AuditWriteRequest audit = new AuditWriteRequest();
        Long actorId = operatorContextResolver.actorId();
        if (actorId != null) {
            audit.setActorId(actorId);
        }
        audit.setActorName(operatorContextResolver.actorName());
        audit.setActorRole(operatorContextResolver.actorRole());
        audit.setModule("ROLE");
        audit.setEventType(action);
        audit.setAction(action);
        audit.setTargetType("ROLE");
        audit.setTargetId(roleId);
        audit.setTargetName(roleName);
        audit.setBeforeJson(before == null ? null : "{\"value\":\"" + before + "\"}");
        audit.setAfterJson(after == null ? null : "{\"value\":\"" + after + "\"}");
        auditService.record(audit);
    }

    public RoleEntity requireEnabledByCode(String roleCode) {
        if (isBlank(roleCode)) {
            return null;
        }
        RoleEntity role = roleRepository.findByRoleCodeAndDeletedFalse(roleCode.trim().toUpperCase())
            .orElseThrow(() -> new BizException("ROLE_NOT_FOUND", "role not found"));
        if (!"ENABLED".equals(role.getStatus())) {
            throw new BizException("ROLE_DISABLED", "role is disabled");
        }
        return role;
    }

    private RoleEntity findById(Long id) {
        RoleEntity entity = roleRepository.findById(id)
            .orElseThrow(() -> new BizException("ROLE_NOT_FOUND", "role not found"));
        if (entity.isDeleted()) {
            throw new BizException("ROLE_NOT_FOUND", "role not found");
        }
        return entity;
    }

    private RoleResponse toResponse(RoleEntity entity) {
        RoleResponse response = new RoleResponse();
        response.setId(entity.getId());
        response.setRoleCode(entity.getRoleCode());
        response.setRoleName(entity.getRoleName());
        response.setStatus(entity.getStatus());
        response.setDataScope(entity.getDataScope());
        response.setRemark(entity.getRemark());
        response.setSystem(entity.isSystem());
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());
        return response;
    }

    private String normalizeStatus(String status, String defaultValue) {
        if (isBlank(status)) {
            return defaultValue;
        }
        String normalized = status.trim().toUpperCase();
        if (!ALLOWED_STATUS.contains(normalized)) {
            throw new BizException("INVALID_STATUS", "status must be ENABLED/DISABLED");
        }
        return normalized;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
