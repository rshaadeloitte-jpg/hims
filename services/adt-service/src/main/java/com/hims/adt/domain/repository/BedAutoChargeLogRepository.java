package com.hims.adt.domain.repository;

import com.hims.adt.domain.model.BedAutoChargeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.sql.Date;
import java.util.List;

public interface BedAutoChargeLogRepository extends JpaRepository<BedAutoChargeLog, Long> {
    boolean existsByAdmissionIdAndChargeDate(Long admissionId, Date chargeDate);
    List<BedAutoChargeLog> findByChargeDateOrderByIdDesc(Date chargeDate);

    @Query(value = "SELECT nextval('ihms_adt.t_bed_auto_charge_log_seq')", nativeQuery = true)
    long nextId();
}
