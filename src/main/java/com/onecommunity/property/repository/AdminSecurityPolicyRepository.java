package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AdminSecurityPolicyEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminSecurityPolicyRepository extends JpaRepository<AdminSecurityPolicyEntity, Long> {

    Optional<AdminSecurityPolicyEntity> findByRoleCode(String roleCode);
}
