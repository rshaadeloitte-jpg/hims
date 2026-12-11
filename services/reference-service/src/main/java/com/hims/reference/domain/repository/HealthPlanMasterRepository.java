package com.hims.reference.domain.repository;

import com.hims.reference.domain.model.HealthPlanMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface HealthPlanMasterRepository extends JpaRepository<HealthPlanMaster, Long> {
    Optional<HealthPlanMaster> findByPlanCode(String planCode);
    List<HealthPlanMaster> findByCompanyId(Long companyId);
    List<HealthPlanMaster> findByDocStatus(String docStatus);

    @Query(value = "SELECT nextval('ihms_master.health_plan_master_seq')", nativeQuery = true)
    long nextId();
}
