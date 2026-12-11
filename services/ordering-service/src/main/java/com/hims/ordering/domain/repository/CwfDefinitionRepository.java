package com.hims.ordering.domain.repository;

import com.hims.ordering.domain.model.CwfDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CwfDefinitionRepository extends JpaRepository<CwfDefinition, Long> {
    List<CwfDefinition> findByServiceTypeAndDocStatus(String serviceType, String docStatus);

    @Query(value = "SELECT nextval('ihms_ordering.cwf_definition_seq')", nativeQuery = true)
    long nextId();
}
