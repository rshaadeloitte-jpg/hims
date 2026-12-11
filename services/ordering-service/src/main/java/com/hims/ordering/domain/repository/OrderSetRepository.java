package com.hims.ordering.domain.repository;

import com.hims.ordering.domain.model.OrderSet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface OrderSetRepository extends JpaRepository<OrderSet, Long> {
    Optional<OrderSet> findByCode(String code);
    List<OrderSet> findByCategoryAndDocStatus(String category, String docStatus);

    @Query(value = "SELECT nextval('ihms_ordering.order_set_seq')", nativeQuery = true)
    long nextId();
}
