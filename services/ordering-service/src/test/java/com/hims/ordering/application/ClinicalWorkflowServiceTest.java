package com.hims.ordering.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.ordering.application.exceptions.InvalidOrderException;
import com.hims.ordering.domain.model.ClinicalOrder;
import com.hims.ordering.domain.model.OrderSet;
import com.hims.ordering.domain.model.OrderWorkflowStep;
import com.hims.ordering.domain.repository.CwfDefinitionRepository;
import com.hims.ordering.domain.repository.ExternalOrderDetailRepository;
import com.hims.ordering.domain.repository.OrderSetRepository;
import com.hims.ordering.domain.repository.OrderWorkflowStepRepository;
import com.hims.ordering.domain.repository.ScwfDefinitionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClinicalWorkflowServiceTest {

    @Mock private OrderSetRepository orderSetRepo;
    @Mock private CwfDefinitionRepository cwfRepo;
    @Mock private ScwfDefinitionRepository scwfRepo;
    @Mock private OrderWorkflowStepRepository stepRepo;
    @Mock private ExternalOrderDetailRepository externalRepo;
    @Mock private OrderService orderService;

    private final ObjectMapper mapper = new ObjectMapper();
    private ClinicalWorkflowService service;

    @BeforeEach
    void setUp() {
        service = new ClinicalWorkflowService(
                orderSetRepo, cwfRepo, scwfRepo, stepRepo, externalRepo, orderService, mapper);
    }

    @Test
    void createAndApplyOrderSet_ok() throws Exception {
        when(orderSetRepo.nextId()).thenReturn(1L);
        when(orderSetRepo.findByCode("FEVER-PANEL")).thenReturn(Optional.empty());
        when(orderSetRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var createBody = mapper.readTree("""
                {"code":"FEVER-PANEL","name":"Fever Panel","category":"LAB","status":"ACTIVE",
                 "items":[{"id":"1","serviceType":"LAB","serviceId":101,"serviceName":"CBC","qty":1,"priority":"ROUTINE"}]}
                """);
        Map<String, Object> created = service.createOrderSet(createBody);
        assertThat(created.get("code")).isEqualTo("FEVER-PANEL");

        OrderSet stored = new OrderSet();
        stored.setId(1L); stored.setCode("FEVER-PANEL"); stored.setCategory("LAB");
        stored.setDocStatus("ACTIVE");
        stored.setItemsJson("[{\"id\":\"1\",\"serviceType\":\"LAB\",\"serviceId\":101,\"serviceName\":\"CBC\",\"qty\":1,\"priority\":\"ROUTINE\"}]");
        when(orderSetRepo.findById(1L)).thenReturn(Optional.of(stored));

        ClinicalOrder order = new ClinicalOrder();
        order.setOrderId(99L); order.setPatientId(42L);
        when(orderService.create(any(), any(), any(), any(), any(), any(), any(), anyList())).thenReturn(order);
        when(cwfRepo.findByServiceTypeAndDocStatus("LAB", "ACTIVE")).thenReturn(List.of());

        var applyBody = mapper.readTree("""
                {"orderSetId":1,"patientId":42,"encounterId":7}
                """);
        List<ClinicalOrder> orders = service.applyOrderSet(applyBody);
        assertThat(orders).hasSize(1);
        assertThat(orders.get(0).getOrderId()).isEqualTo(99L);
    }

    @Test
    void workflowStep_cannotSkipMandatory_andEnforcesOrder() {
        ClinicalOrder order = new ClinicalOrder();
        order.setOrderId(50L);
        when(orderService.get(50L)).thenReturn(order);

        OrderWorkflowStep s1 = new OrderWorkflowStep();
        s1.setId(1L); s1.setOrderId(50L); s1.setStepId(1L); s1.setStepName("Doctor Sign");
        s1.setStepOrder(1); s1.setRole("DOCTOR"); s1.setIsMandatory(true); s1.setStepStatus("IN_PROGRESS");

        OrderWorkflowStep s2 = new OrderWorkflowStep();
        s2.setId(2L); s2.setOrderId(50L); s2.setStepId(2L); s2.setStepName("Lab Verify");
        s2.setStepOrder(2); s2.setRole("LAB_TECH"); s2.setIsMandatory(true); s2.setStepStatus("PENDING");

        when(stepRepo.findByOrderIdOrderByStepOrderAsc(50L)).thenReturn(List.of(s1, s2));
        when(stepRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> service.advanceWorkflowStep(50L, 1L, "SKIP", null, "doc1"))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("Mandatory");

        assertThatThrownBy(() -> service.advanceWorkflowStep(50L, 2L, "COMPLETE", null, "tech1"))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("Prior mandatory");

        List<Map<String, Object>> after = service.advanceWorkflowStep(50L, 1L, "COMPLETE", "Approved", "doc1");
        assertThat(after.get(0).get("status")).isEqualTo("COMPLETED");
        assertThat(after.get(1).get("status")).isEqualTo("IN_PROGRESS");
    }

    @Test
    void createExternalOrder_ok() throws Exception {
        ClinicalOrder order = new ClinicalOrder();
        order.setOrderId(77L); order.setPatientId(5L); order.setEncounterId(12L);
        when(orderService.get(77L)).thenReturn(order);
        when(externalRepo.nextId()).thenReturn(3L);
        when(externalRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var body = mapper.readTree("""
                {"externalLabName":"SRL Diagnostics","testName":"BRCA1","sampleType":"Blood"}
                """);
        Map<String, Object> out = service.createExternalOrder(77L, body);
        assertThat(out.get("id")).isEqualTo(3L);
        assertThat(out.get("externalLabName")).isEqualTo("SRL Diagnostics");
        assertThat(out.get("status")).isEqualTo("PENDING");
    }
}
