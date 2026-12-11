package com.hims.ordering.domain.repository;

import com.hims.ordering.domain.model.OrderWorkflowStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OrderWorkflowStepRepository extends JpaRepository<OrderWorkflowStep, Long> {
    List<OrderWorkflowStep> findByOrderIdOrderByStepOrderAsc(Long orderId);

    @Query(value = "SELECT nextval('ihms_ordering.order_workflow_step_seq')", nativeQuery = true)
    long nextId();
}
