package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.SystemConfigEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemConfigRepository extends JpaRepository<SystemConfigEntity, Long> {

    Optional<SystemConfigEntity> findByConfigKey(String configKey);

    List<SystemConfigEntity> findByConfigGroupOrderByConfigKeyAsc(String configGroup);

    List<SystemConfigEntity> findByEnabledTrueOrderByConfigGroupAscConfigKeyAsc();
}
