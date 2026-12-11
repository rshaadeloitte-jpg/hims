package com.hims.reference.domain.repository;

import com.hims.reference.domain.model.PackageMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PackageMasterRepository extends JpaRepository<PackageMaster, Long> {
    Optional<PackageMaster> findByPackageCode(String packageCode);
    List<PackageMaster> findByDocStatus(String docStatus);

    @Query(value = "SELECT nextval('ihms_master.package_master_seq')", nativeQuery = true)
    long nextId();
}
