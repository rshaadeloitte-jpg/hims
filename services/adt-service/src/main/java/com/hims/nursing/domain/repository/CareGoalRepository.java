package com.hims.nursing.domain.repository;

import com.hims.nursing.domain.model.CareGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CareGoalRepository extends JpaRepository<CareGoal, Long> {
    List<CareGoal> findByCarePlanIdOrderByGoalIdAsc(Long carePlanId);

    @Query(value = "SELECT nextval('ihms_nursing.t_care_goal_seq')", nativeQuery = true)
    long nextId();
}
