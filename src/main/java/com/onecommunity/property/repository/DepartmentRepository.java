package com.onecommunity.property.repository;

import com.onecommunity.property.domain.entity.DepartmentEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DepartmentRepository extends JpaRepository<DepartmentEntity, Long>, JpaSpecificationExecutor<DepartmentEntity> {

    Optional<DepartmentEntity> findByDeptCodeAndDeletedFalse(String deptCode);

    Optional<DepartmentEntity> findByDeptNameAndDeletedFalse(String deptName);

    boolean existsByDeptCodeAndDeletedFalse(String deptCode);

    boolean existsByDeptNameAndDeletedFalse(String deptName);
}
