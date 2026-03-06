package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AdminOwnerCreateRequest;
import com.onecommunity.property.controller.dto.AdminOwnerResponse;
import com.onecommunity.property.controller.dto.AdminOwnerTagUpdateRequest;
import com.onecommunity.property.controller.dto.AdminOwnerUpdateRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class AdminOwnerService {

    private static final String OWNER_ROLE = "OWNER";
    private static final List<String> ALLOWED_OWNER_STATUS = List.of("ENABLED", "DISABLED", "CANCELLED");

    private final UserRepository userRepository;
    private final PasswordCodec passwordCodec;

    public AdminOwnerService(UserRepository userRepository, PasswordCodec passwordCodec) {
        this.userRepository = userRepository;
        this.passwordCodec = passwordCodec;
    }

    public PagedResponse<AdminOwnerResponse> list(int page, int size, String status, String keyword,
        Boolean blacklisted, Boolean favorite) {
        Specification<UserEntity> specification = buildOwnerSpec(status, keyword, blacklisted, favorite);

        Page<UserEntity> result = userRepository.findAll(
            specification,
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PagedResponse.of(result.getContent().stream().map(this::toResponse).toList(), page, size, result.getTotalElements());
    }

    public List<AdminOwnerResponse> export(String status, String keyword, Boolean blacklisted, Boolean favorite) {
        Specification<UserEntity> specification = buildOwnerSpec(status, keyword, blacklisted, favorite);
        return userRepository.findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt")).stream()
            .map(this::toResponse)
            .toList();
    }

    public AdminOwnerResponse getById(Long ownerId) {
        return toResponse(findOwner(ownerId));
    }

    @Transactional
    public AdminOwnerResponse create(AdminOwnerCreateRequest request) {
        if (userRepository.existsByMobileAndRoleIn(request.getMobile(), List.of(OWNER_ROLE))) {
            throw new BizException("OWNER_ALREADY_EXISTS", "owner account already exists with this mobile");
        }

        UserEntity entity = new UserEntity();
        entity.setUid("O-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        entity.setRole(OWNER_ROLE);
        entity.setName(request.getName().trim());
        entity.setMobile(request.getMobile().trim());
        entity.setStatus(resolveStatus(request.getStatus()));
        entity.setPasswordHash(passwordCodec.hash(request.getPassword()));
        entity.setBuildings(trimToNull(request.getBuildings()));
        entity.setBlacklisted(Boolean.TRUE.equals(request.getBlacklisted()));
        entity.setFavorite(Boolean.TRUE.equals(request.getFavorite()));
        entity.setAdminRemark(trimToNull(request.getAdminRemark()));
        entity.setDeleted(false);
        entity = userRepository.save(entity);
        return toResponse(entity);
    }

    @Transactional
    public AdminOwnerResponse update(Long ownerId, AdminOwnerUpdateRequest request) {
        UserEntity owner = findOwner(ownerId);
        String mobile = request.getMobile().trim();
        if (!mobile.equals(owner.getMobile())
            && userRepository.existsByMobileAndRoleIn(mobile, List.of(OWNER_ROLE))) {
            throw new BizException("OWNER_ALREADY_EXISTS", "owner account already exists with this mobile");
        }
        owner.setName(request.getName().trim());
        owner.setMobile(mobile);
        owner.setStatus(resolveStatus(request.getStatus()));
        owner.setBuildings(trimToNull(request.getBuildings()));
        if (!isBlank(request.getPassword())) {
            owner.setPasswordHash(passwordCodec.hash(request.getPassword().trim()));
        }
        owner = userRepository.save(owner);
        return toResponse(owner);
    }

    @Transactional
    public AdminOwnerResponse updateTags(Long ownerId, AdminOwnerTagUpdateRequest request) {
        UserEntity owner = findOwner(ownerId);
        if (request.getBlacklisted() != null) {
            owner.setBlacklisted(request.getBlacklisted());
        }
        if (request.getFavorite() != null) {
            owner.setFavorite(request.getFavorite());
        }
        if (request.getAdminRemark() != null) {
            owner.setAdminRemark(request.getAdminRemark().trim());
        }
        owner = userRepository.save(owner);
        return toResponse(owner);
    }

    @Transactional
    public void delete(Long ownerId) {
        UserEntity owner = findOwner(ownerId);
        owner.setDeleted(true);
        owner.setStatus("DISABLED");
        userRepository.save(owner);
    }

    private UserEntity findOwner(Long ownerId) {
        UserEntity owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new BizException("OWNER_NOT_FOUND", "owner not found"));
        if (!OWNER_ROLE.equals(owner.getRole()) || owner.isDeleted()) {
            throw new BizException("OWNER_NOT_FOUND", "owner not found");
        }
        return owner;
    }

    private AdminOwnerResponse toResponse(UserEntity entity) {
        AdminOwnerResponse response = new AdminOwnerResponse();
        response.setId(entity.getId());
        response.setUid(entity.getUid());
        response.setName(entity.getName());
        response.setMobile(entity.getMobile());
        response.setStatus(entity.getStatus());
        response.setBuildings(entity.getBuildings());
        response.setWechatBound(!isBlank(entity.getWechatOpenId()));
        response.setBlacklisted(entity.isBlacklisted());
        response.setFavorite(entity.isFavorite());
        response.setAdminRemark(entity.getAdminRemark());
        response.setLastLoginAt(entity.getLastLoginAt());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private Specification<UserEntity> buildOwnerSpec(
        String status,
        String keyword,
        Boolean blacklisted,
        Boolean favorite
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("role"), OWNER_ROLE));
            predicates.add(cb.isFalse(root.get("deleted")));
            if (!isBlank(status)) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (!isBlank(keyword)) {
                String kw = keyword.trim();
                predicates.add(cb.or(
                    cb.like(root.get("name"), "%" + kw + "%"),
                    cb.like(root.get("mobile"), "%" + kw + "%"),
                    cb.like(root.get("uid"), "%" + kw + "%")
                ));
            }
            if (blacklisted != null) {
                predicates.add(blacklisted ? cb.isTrue(root.get("blacklisted")) : cb.isFalse(root.get("blacklisted")));
            }
            if (favorite != null) {
                predicates.add(favorite ? cb.isTrue(root.get("favorite")) : cb.isFalse(root.get("favorite")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String resolveStatus(String status) {
        String normalized = isBlank(status) ? "ENABLED" : status.trim().toUpperCase();
        if (!ALLOWED_OWNER_STATUS.contains(normalized)) {
            throw new BizException("INVALID_STATUS", "status must be ENABLED/DISABLED/CANCELLED");
        }
        return normalized;
    }
}
