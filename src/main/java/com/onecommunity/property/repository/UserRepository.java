package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.UserEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long>, JpaSpecificationExecutor<UserEntity> {

    Optional<UserEntity> findFirstByMobile(String mobile);

    Optional<UserEntity> findFirstByMobileAndRoleIn(String mobile, Collection<String> roles);

    boolean existsByMobileAndRoleIn(String mobile, Collection<String> roles);

    List<UserEntity> findByRoleInOrderByCreatedAtDesc(Collection<String> roles);

    List<UserEntity> findByRoleInAndStatusOrderByCreatedAtDesc(Collection<String> roles, String status);

    Optional<UserEntity> findByWechatOpenId(String wechatOpenId);

    boolean existsByWechatOpenId(String wechatOpenId);

    @Query("SELECT u FROM UserEntity u WHERE u.deleted = false AND " +
           "(:roles IS NULL OR u.role IN :roles) AND " +
           "(:status IS NULL OR u.status = :status) AND " +
           "(:keyword IS NULL OR u.name LIKE %:keyword% OR u.mobile LIKE %:keyword%)")
    Page<UserEntity> findByFilters(@Param("roles") Collection<String> roles,
                                   @Param("status") String status,
                                   @Param("keyword") String keyword,
                                   Pageable pageable);

    long countByRoleInAndStatusAndDeletedFalse(Collection<String> roles, String status);
}
