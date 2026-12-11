package com.hims.ordering.domain.repository;

import com.hims.ordering.domain.model.ExternalOrderDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ExternalOrderDetailRepository extends JpaRepository<ExternalOrderDetail, Long> {
    List<ExternalOrderDetail> findByOrderIdOrderByIdAsc(Long orderId);

    @Query(value = "SELECT nextval('ihms_ordering.external_order_detail_seq')", nativeQuery = true)
    long nextId();
}
