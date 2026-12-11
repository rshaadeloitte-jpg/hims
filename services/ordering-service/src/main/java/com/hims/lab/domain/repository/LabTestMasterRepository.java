package com.hims.lab.domain.repository;

import com.hims.lab.domain.model.LabTestMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface LabTestMasterRepository extends JpaRepository<LabTestMaster, Long> {
    List<LabTestMaster> findByStatusTrueOrderByTestNameAsc();

    @Query(value = "SELECT nextval('ihms_lab.t_lab_test_master_seq')", nativeQuery = true)
    long nextId();
}
