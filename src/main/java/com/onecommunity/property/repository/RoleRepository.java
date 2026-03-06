package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.RoleEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RoleRepository extends JpaRepository<RoleEntity, Long>, JpaSpecificationExecutor<RoleEntity> {

    Optional<RoleEntity> findByRoleCodeAndDeletedFalse(String roleCode);

    Optional<RoleEntity> findByRoleNameAndDeletedFalse(String roleName);

    boolean existsByRoleCodeAndDeletedFalse(String roleCode);

    boolean existsByRoleNameAndDeletedFalse(String roleName);

    List<RoleEntity> findByDeletedFalse();
}
