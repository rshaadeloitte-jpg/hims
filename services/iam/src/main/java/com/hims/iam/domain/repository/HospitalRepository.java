package com.hims.iam.domain.repository;

import com.hims.iam.domain.model.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HospitalRepository extends JpaRepository<Hospital, Long> {

    Optional<Hospital> findByCodeIgnoreCase(String code);

    List<Hospital> findByOrderByIdDesc();

    long countByLifecycleStatus(String lifecycleStatus);

    long countByOnboardingStatus(String onboardingStatus);
}
