package com.hims.nursing.domain.repository;

import com.hims.nursing.domain.model.CareIntervention;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CareInterventionRepository extends JpaRepository<CareIntervention, Long> {
    List<CareIntervention> findByCarePlanIdOrderByInterventionIdAsc(Long carePlanId);

    @Query(value = "SELECT nextval('ihms_nursing.t_care_intervention_seq')", nativeQuery = true)
    long nextId();
}
