package com.hims.iam.domain.repository;

import com.hims.iam.domain.model.UserDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserDetailRepository extends JpaRepository<UserDetail, Long> {

    Optional<UserDetail> findByUsernameIgnoreCase(String username);

    List<UserDetail> findByStatusTrueOrderByIdAsc();

    List<UserDetail> findByStatusTrueAndUnitIdOrderByIdAsc(Long unitId);

    long countByUnitId(Long unitId);

    long countByUnitIdAndStatusTrue(Long unitId);

    Optional<UserDetail> findFirstByUnitIdAndStatusTrueOrderByIdAsc(Long unitId);

    /** Counts in the database so parallel guesses cannot slip past the limit. */
    @Transactional
    @Modifying
    @Query(value = """
            UPDATE ihms_iam.t_userdetails
            SET locked_until = CASE WHEN failed_attempts + 1 >= :max THEN CAST(:until AS timestamptz) ELSE locked_until END,
                failed_attempts = CASE WHEN failed_attempts + 1 >= :max THEN 0 ELSE failed_attempts + 1 END
            WHERE id = :id
            """, nativeQuery = true)
    void recordFailedLogin(@Param("id") Long id, @Param("max") int max, @Param("until") Instant until);

    @Transactional
    @Modifying
    @Query(value = "UPDATE ihms_iam.t_userdetails SET failed_attempts = 0, locked_until = NULL WHERE id = :id", nativeQuery = true)
    void clearFailedLogins(@Param("id") Long id);
}
