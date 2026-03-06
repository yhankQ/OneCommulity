package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.AiProviderConfigEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiProviderConfigRepository extends JpaRepository<AiProviderConfigEntity, Long> {

    Optional<AiProviderConfigEntity> findByProviderCode(String providerCode);

    Optional<AiProviderConfigEntity> findByActiveTrue();

    List<AiProviderConfigEntity> findAllByOrderByIdAsc();
}
