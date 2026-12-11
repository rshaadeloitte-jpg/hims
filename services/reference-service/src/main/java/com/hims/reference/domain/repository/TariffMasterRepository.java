package com.hims.reference.domain.repository;

import com.hims.reference.domain.model.TariffMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TariffMasterRepository extends JpaRepository<TariffMaster, Long> {
    List<TariffMaster> findByServiceCategory(String serviceCategory);
    List<TariffMaster> findByDocStatus(String docStatus);
    List<TariffMaster> findByServiceId(Long serviceId);

    @Query(value = "SELECT nextval('ihms_master.tariff_master_seq')", nativeQuery = true)
    long nextId();
}
