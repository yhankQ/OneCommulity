package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.SensitiveWordEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SensitiveWordRepository extends JpaRepository<SensitiveWordEntity, Long> {

    List<SensitiveWordEntity> findByEnabledTrue();
}
