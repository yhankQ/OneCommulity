package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AdminLoginLockEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminLoginLockRepository extends JpaRepository<AdminLoginLockEntity, Long> {

    Optional<AdminLoginLockEntity> findByMobileAndRoleCode(String mobile, String roleCode);
}
