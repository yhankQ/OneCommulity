package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.SystemConfigHistoryEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemConfigHistoryRepository extends JpaRepository<SystemConfigHistoryEntity, Long> {

    Optional<SystemConfigHistoryEntity> findByConfigKeyAndVersionNo(String configKey, long versionNo);

    List<SystemConfigHistoryEntity> findTop20ByConfigKeyOrderByVersionNoDesc(String configKey);
}
