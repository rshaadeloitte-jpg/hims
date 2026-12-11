package com.hims.ordering.domain.repository;

import com.hims.ordering.domain.model.ScwfDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ScwfDefinitionRepository extends JpaRepository<ScwfDefinition, Long> {
    List<ScwfDefinition> findByServiceTypeAndDocStatus(String serviceType, String docStatus);

    @Query(value = "SELECT nextval('ihms_ordering.scwf_definition_seq')", nativeQuery = true)
    long nextId();
}
