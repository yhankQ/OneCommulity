package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AdminIpWhitelistEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminIpWhitelistRepository extends JpaRepository<AdminIpWhitelistEntity, Long> {

    List<AdminIpWhitelistEntity> findByRoleCodeAndEnabledTrueOrderByCreatedAtDesc(String roleCode);
}
