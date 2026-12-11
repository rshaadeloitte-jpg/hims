package com.hims.radiology.domain.repository;

import com.hims.radiology.domain.model.RadStudyMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RadStudyMasterRepository extends JpaRepository<RadStudyMaster, Long> {
    List<RadStudyMaster> findByStatusTrueOrderByItemNameAsc();

    @Query(value = "SELECT nextval('ihms_rad.t_rad_study_master_seq')", nativeQuery = true)
    long nextId();
}
