package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.DepartmentCreateRequest;
import com.onecommunity.property.controller.dto.DepartmentResponse;
import com.onecommunity.property.controller.dto.DepartmentUpdateRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.DepartmentEntity;
import com.onecommunity.property.repository.DepartmentRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {

    private static final List<String> ALLOWED_STATUS = List.of("ENABLED", "DISABLED");

    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;
    private final OperatorContextResolver operatorContextResolver;

    public DepartmentService(DepartmentRepository departmentRepository, AuditService auditService,
        OperatorContextResolver operatorContextResolver) {
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
        this.operatorContextResolver = operatorContextResolver;
    }

    @Transactional
    public DepartmentResponse create(DepartmentCreateRequest request) {
        String code = request.getDeptCode().trim().toUpperCase();
        String name = request.getDeptName().trim();
        if (departmentRepository.existsByDeptCodeAndDeletedFalse(code)) {
            throw new BizException("DEPT_CODE_EXISTS", "department code already exists");
        }
        if (departmentRepository.existsByDeptNameAndDeletedFalse(name)) {
            throw new BizException("DEPT_NAME_EXISTS", "department name already exists");
        }

        DepartmentEntity entity = new DepartmentEntity();
        entity.setDeptCode(code);
        entity.setDeptName(name);
        entity.setParentId(request.getParentId());
        entity.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        entity.setStatus(normalizeStatus(request.getStatus(), "ENABLED"));
        entity.setRemark(request.getRemark());
        DepartmentResponse response = toResponse(departmentRepository.save(entity));
        writeAudit("CREATE", entity.getId(), entity.getDeptName(), null, entity.getDeptName());
        return response;
    }

    public PagedResponse<DepartmentResponse> list(int page, int size, String keyword, String status, Long parentId) {
        Page<DepartmentEntity> result = departmentRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));
            if (!isBlank(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("deptCode")), like), cb.like(cb.lower(root.get("deptName")), like)));
            }
            if (!isBlank(status)) {
                predicates.add(cb.equal(root.get("status"), normalizeStatus(status, null)));
            }
            if (parentId != null) {
                predicates.add(cb.equal(root.get("parentId"), parentId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        }, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "sortNo").and(Sort.by("id"))));

        List<DepartmentResponse> content = result.getContent().stream().map(this::toResponse).toList();
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    public DepartmentResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentUpdateRequest request) {
        DepartmentEntity entity = findById(id);
        String newName = request.getDeptName().trim();
        if (!entity.getDeptName().equals(newName) && departmentRepository.existsByDeptNameAndDeletedFalse(newName)) {
            throw new BizException("DEPT_NAME_EXISTS", "department name already exists");
        }
        entity.setDeptName(newName);
        entity.setParentId(request.getParentId());
        entity.setSortNo(request.getSortNo() == null ? entity.getSortNo() : request.getSortNo());
        entity.setRemark(request.getRemark());
        String before = entity.getDeptName();
        DepartmentResponse response = toResponse(departmentRepository.save(entity));
        writeAudit("UPDATE", entity.getId(), entity.getDeptName(), before, entity.getDeptName());
        return response;
    }

    @Transactional
    public DepartmentResponse updateStatus(Long id, String status) {
        DepartmentEntity entity = findById(id);
        entity.setStatus(normalizeStatus(status, null));
        String before = entity.getStatus();
        DepartmentResponse response = toResponse(departmentRepository.save(entity));
        writeAudit("STATUS_CHANGE", entity.getId(), entity.getDeptName(), before, entity.getStatus());
        return response;
    }

    @Transactional
    public void delete(Long id) {
        DepartmentEntity entity = findById(id);
        entity.setDeleted(true);
        departmentRepository.save(entity);
        writeAudit("DELETE", entity.getId(), entity.getDeptName(), entity.getDeptName(), null);
    }

    private void writeAudit(String action, Long deptId, String deptName, String before, String after) {
        AuditWriteRequest audit = new AuditWriteRequest();
        Long actorId = operatorContextResolver.actorId();
        if (actorId != null) {
            audit.setActorId(actorId);
        }
        audit.setActorName(operatorContextResolver.actorName());
        audit.setActorRole(operatorContextResolver.actorRole());
        audit.setModule("DEPARTMENT");
        audit.setEventType(action);
        audit.setAction(action);
        audit.setTargetType("DEPARTMENT");
        audit.setTargetId(deptId);
        audit.setTargetName(deptName);
        audit.setBeforeJson(before == null ? null : "{\"value\":\"" + before + "\"}");
        audit.setAfterJson(after == null ? null : "{\"value\":\"" + after + "\"}");
        auditService.record(audit);
    }

    public DepartmentEntity requireEnabledByName(String deptName) {
        if (isBlank(deptName)) {
            return null;
        }
        DepartmentEntity department = departmentRepository.findByDeptNameAndDeletedFalse(deptName.trim())
            .orElseThrow(() -> new BizException("DEPARTMENT_NOT_FOUND", "department not found"));
        if (!"ENABLED".equals(department.getStatus())) {
            throw new BizException("DEPARTMENT_DISABLED", "department is disabled");
        }
        return department;
    }

    private DepartmentEntity findById(Long id) {
        DepartmentEntity entity = departmentRepository.findById(id)
            .orElseThrow(() -> new BizException("DEPARTMENT_NOT_FOUND", "department not found"));
        if (entity.isDeleted()) {
            throw new BizException("DEPARTMENT_NOT_FOUND", "department not found");
        }
        return entity;
    }

    private DepartmentResponse toResponse(DepartmentEntity entity) {
        DepartmentResponse response = new DepartmentResponse();
        response.setId(entity.getId());
        response.setDeptCode(entity.getDeptCode());
        response.setDeptName(entity.getDeptName());
        response.setParentId(entity.getParentId());
        response.setSortNo(entity.getSortNo());
        response.setStatus(entity.getStatus());
        response.setRemark(entity.getRemark());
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
