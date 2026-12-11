package com.hims.ordering.application;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.ordering.application.exceptions.InvalidOrderException;
import com.hims.ordering.application.exceptions.OrderNotFoundException;
import com.hims.ordering.domain.model.ClinicalOrder;
import com.hims.ordering.domain.model.CwfDefinition;
import com.hims.ordering.domain.model.ExternalOrderDetail;
import com.hims.ordering.domain.model.OrderItem;
import com.hims.ordering.domain.model.OrderSet;
import com.hims.ordering.domain.model.OrderWorkflowStep;
import com.hims.ordering.domain.model.ScwfDefinition;
import com.hims.ordering.domain.repository.CwfDefinitionRepository;
import com.hims.ordering.domain.repository.ExternalOrderDetailRepository;
import com.hims.ordering.domain.repository.OrderSetRepository;
import com.hims.ordering.domain.repository.OrderWorkflowStepRepository;
import com.hims.ordering.domain.repository.ScwfDefinitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * M08 Clinical Orders extensions: Order Sets (batch instantiation), CWF/SCWF
 * multi-step clinical workflow definitions & runtime approval state machine,
 * External Order Details (legacy T_EXTERNALORDERDETAILS), and Investigations view.
 */
@Service
public class ClinicalWorkflowService {

    private static final long ACTOR = 1L;
    private static final Set<String> SERVICE_TYPES = Set.of(
            "CONSULT", "LAB", "RADIOLOGY", "NURSING", "PROCEDURE", "CONSUMABLES", "MISCELLANEOUS");
    private static final Set<String> WORKFLOW_ROLES = Set.of(
            "DOCTOR", "NURSE", "LAB_TECH", "RAD_TECH", "PHARMACIST");

    private final OrderSetRepository orderSetRepo;
    private final CwfDefinitionRepository cwfRepo;
    private final ScwfDefinitionRepository scwfRepo;
    private final OrderWorkflowStepRepository stepRepo;
    private final ExternalOrderDetailRepository externalRepo;
    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    public ClinicalWorkflowService(
            OrderSetRepository orderSetRepo,
            CwfDefinitionRepository cwfRepo,
            ScwfDefinitionRepository scwfRepo,
            OrderWorkflowStepRepository stepRepo,
            ExternalOrderDetailRepository externalRepo,
            OrderService orderService,
            ObjectMapper objectMapper) {
        this.orderSetRepo = orderSetRepo;
        this.cwfRepo = cwfRepo;
        this.scwfRepo = scwfRepo;
        this.stepRepo = stepRepo;
        this.externalRepo = externalRepo;
        this.orderService = orderService;
        this.objectMapper = objectMapper;
    }

    // ---- Order Sets ---------------------------------------------------------

    @Transactional
    public Map<String, Object> createOrderSet(JsonNode body) {
        requireBody(body);
        String code = requireText(body, "code");
        String name = requireText(body, "name");
        String category = validateServiceType(requireText(body, "category"));
        JsonNode items = body.path("items");
        if (!items.isArray() || items.isEmpty()) {
            throw new InvalidOrderException("BEXA003", "Order set requires at least one item");
        }
        if (orderSetRepo.findByCode(code).isPresent()) {
            throw new InvalidOrderException("BEXA003", "Duplicate order set code: " + code);
        }

        OrderSet os = new OrderSet();
        os.setId(orderSetRepo.nextId());
        os.setCode(code);
        os.setName(name);
        os.setCategory(category);
        os.setDescription(optionalText(body, "description"));
        os.setDiagnosisId(optionalLong(body, "diagnosisId"));
        os.setItemsJson(toJson(items));
        os.setDocStatus(validateDocStatus(optionalText(body, "status")));
        os.setUnitId(optionalLong(body, "unitId"));
        Timestamp ts = now();
        os.setAddedBy(ACTOR); os.setAddedDatetime(ts);
        os.setUpdatedBy(ACTOR); os.setUpdatedDatetime(ts);
        os.setActiveFlag(true); os.setSynchronizedd(false);
        return toOrderSetDto(orderSetRepo.save(os));
    }

    @Transactional
    public Map<String, Object> updateOrderSet(long id, JsonNode body) {
        requireBody(body);
        OrderSet os = loadOrderSet(id);
        if (body.hasNonNull("code")) os.setCode(requireText(body, "code"));
        if (body.hasNonNull("name")) os.setName(requireText(body, "name"));
        if (body.hasNonNull("category")) os.setCategory(validateServiceType(requireText(body, "category")));
        if (body.has("description")) os.setDescription(optionalText(body, "description"));
        if (body.has("diagnosisId")) os.setDiagnosisId(optionalLong(body, "diagnosisId"));
        if (body.has("items") && body.path("items").isArray()) {
            if (body.path("items").isEmpty()) {
                throw new InvalidOrderException("BEXA003", "Order set requires at least one item");
            }
            os.setItemsJson(toJson(body.path("items")));
        }
        if (body.hasNonNull("status")) os.setDocStatus(validateDocStatus(body.path("status").asText()));
        os.setUpdatedBy(ACTOR);
        os.setUpdatedDatetime(now());
        return toOrderSetDto(orderSetRepo.save(os));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderSet(long id) {
        return toOrderSetDto(loadOrderSet(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listOrderSets() {
        return orderSetRepo.findAll().stream().map(this::toOrderSetDto).toList();
    }

    /**
     * Batch-instantiates an active OrderSet into a real ClinicalOrder (emitting OrderInitiated)
     * and attaches any matching active CWF workflow steps.
     */
    @Transactional
    public List<ClinicalOrder> applyOrderSet(JsonNode body) {
        requireBody(body);
        long orderSetId = requirePositiveLong(body, "orderSetId");
        long patientId = requirePositiveLong(body, "patientId");
        Long encounterId = optionalLong(body, "encounterId");
        Long admissionId = optionalLong(body, "admissionId");
        long prescriberId = body.hasNonNull("prescriberId") ? body.path("prescriberId").asLong() : ACTOR;

        OrderSet os = loadOrderSet(orderSetId);
        if (!"ACTIVE".equalsIgnoreCase(os.getDocStatus())) {
            throw new InvalidOrderException("ORD_SET_INACTIVE", "Cannot apply inactive order set: " + os.getCode());
        }
        List<Map<String, Object>> rawItems = parseMapList(os.getItemsJson());
        if (rawItems.isEmpty()) {
            throw new InvalidOrderException("BEXA003", "Order set has no items: " + os.getCode());
        }

        List<OrderService.ItemInput> inputs = new ArrayList<>();
        for (Map<String, Object> item : rawItems) {
            String mappedType = mapToOrderItemType(String.valueOf(item.getOrDefault("serviceType", os.getCategory())));
            long serviceId = item.get("serviceId") != null ? Long.parseLong(String.valueOf(item.get("serviceId"))) : 1L;
            String serviceName = String.valueOf(item.getOrDefault("serviceName", "Service " + serviceId));
            int qty = item.get("qty") != null ? Integer.parseInt(String.valueOf(item.get("qty"))) : 1;
            BigDecimal rate = item.get("rate") != null ? new BigDecimal(String.valueOf(item.get("rate"))) : BigDecimal.ZERO;
            inputs.add(new OrderService.ItemInput(mappedType, serviceId, serviceName, rate, Math.max(1, qty), BigDecimal.ZERO));
        }

        ClinicalOrder created = orderService.create(
                patientId, encounterId, admissionId, prescriberId,
                optionalLong(body, "wardId"), BigDecimal.ZERO, null, inputs);

        instantiateWorkflowStepsIfConfigured(created.getOrderId(), os.getCategory());
        return List.of(created);
    }

    // ---- CWF / SCWF Definitions --------------------------------------------

    @Transactional
    public Map<String, Object> createCwf(JsonNode body) {
        requireBody(body);
        String name = requireText(body, "cwfName");
        String serviceType = validateServiceType(requireText(body, "serviceType"));
        JsonNode steps = requireSteps(body);

        CwfDefinition def = new CwfDefinition();
        def.setCwfId(cwfRepo.nextId());
        def.setCwfName(name);
        def.setServiceType(serviceType);
        def.setSpecialityId(optionalLong(body, "specialityId"));
        def.setDiagnosisId(optionalLong(body, "diagnosisId"));
        def.setStepsJson(toJson(steps));
        def.setDocStatus(validateDocStatus(optionalText(body, "status")));
        def.setUnitId(optionalLong(body, "unitId"));
        Timestamp ts = now();
        def.setAddedBy(ACTOR); def.setAddedDatetime(ts);
        def.setUpdatedBy(ACTOR); def.setUpdatedDatetime(ts);
        def.setActiveFlag(true); def.setSynchronizedd(false);
        return toCwfDto(cwfRepo.save(def));
    }

    @Transactional
    public Map<String, Object> updateCwf(long id, JsonNode body) {
        requireBody(body);
        CwfDefinition def = loadCwf(id);
        if (body.hasNonNull("cwfName")) def.setCwfName(requireText(body, "cwfName"));
        if (body.hasNonNull("serviceType")) def.setServiceType(validateServiceType(requireText(body, "serviceType")));
        if (body.has("steps")) def.setStepsJson(toJson(requireSteps(body)));
        if (body.hasNonNull("status")) def.setDocStatus(validateDocStatus(body.path("status").asText()));
        def.setUpdatedBy(ACTOR);
        def.setUpdatedDatetime(now());
        return toCwfDto(cwfRepo.save(def));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCwf(long id) {
        return toCwfDto(loadCwf(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCwf() {
        return cwfRepo.findAll().stream().map(this::toCwfDto).toList();
    }

    @Transactional
    public Map<String, Object> createScwf(JsonNode body) {
        requireBody(body);
        String name = requireText(body, "scwfName");
        String serviceType = validateServiceType(requireText(body, "serviceType"));
        String condition = requireText(body, "condition");
        JsonNode steps = requireSteps(body);

        ScwfDefinition def = new ScwfDefinition();
        def.setScwfId(scwfRepo.nextId());
        def.setScwfName(name);
        def.setServiceType(serviceType);
        def.setConditionExpr(condition);
        def.setStepsJson(toJson(steps));
        def.setDocStatus(validateDocStatus(optionalText(body, "status")));
        def.setUnitId(optionalLong(body, "unitId"));
        Timestamp ts = now();
        def.setAddedBy(ACTOR); def.setAddedDatetime(ts);
        def.setUpdatedBy(ACTOR); def.setUpdatedDatetime(ts);
        def.setActiveFlag(true); def.setSynchronizedd(false);
        return toScwfDto(scwfRepo.save(def));
    }

    @Transactional
    public Map<String, Object> updateScwf(long id, JsonNode body) {
        requireBody(body);
        ScwfDefinition def = loadScwf(id);
        if (body.hasNonNull("scwfName")) def.setScwfName(requireText(body, "scwfName"));
        if (body.hasNonNull("serviceType")) def.setServiceType(validateServiceType(requireText(body, "serviceType")));
        if (body.hasNonNull("condition")) def.setConditionExpr(requireText(body, "condition"));
        if (body.has("steps")) def.setStepsJson(toJson(requireSteps(body)));
        if (body.hasNonNull("status")) def.setDocStatus(validateDocStatus(body.path("status").asText()));
        def.setUpdatedBy(ACTOR);
        def.setUpdatedDatetime(now());
        return toScwfDto(scwfRepo.save(def));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getScwf(long id) {
        return toScwfDto(loadScwf(id));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listScwf() {
        return scwfRepo.findAll().stream().map(this::toScwfDto).toList();
    }

    // ---- Runtime Order Workflow Steps ---------------------------------------

    @Transactional
    public List<Map<String, Object>> getOrderWorkflowSteps(long orderId) {
        ClinicalOrder order = orderService.get(orderId);
        List<OrderWorkflowStep> steps = stepRepo.findByOrderIdOrderByStepOrderAsc(orderId);
        if (steps.isEmpty() && order.getItems() != null && !order.getItems().isEmpty()) {
            String primaryType = order.getItems().get(0).getItemType();
            steps = instantiateWorkflowStepsIfConfigured(orderId, mapOrderTypeToCwfType(primaryType));
        }
        return steps.stream().map(this::toWorkflowStepDto).toList();
    }

    @Transactional
    public List<Map<String, Object>> advanceWorkflowStep(long orderId, long stepId, String action, String remarks, String actor) {
        orderService.get(orderId); // ensures order exists
        List<OrderWorkflowStep> steps = stepRepo.findByOrderIdOrderByStepOrderAsc(orderId);
        OrderWorkflowStep target = steps.stream()
                .filter(s -> s.getStepId().equals(stepId) || s.getId().equals(stepId))
                .findFirst()
                .orElseThrow(() -> new OrderNotFoundException("NOT_FOUND", "Workflow step not found: " + stepId));

        String act = action == null ? "" : action.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("COMPLETE", "REJECT", "SKIP").contains(act)) {
            throw new InvalidOrderException("BEXA003", "action must be COMPLETE, REJECT, or SKIP");
        }
        if ("SKIP".equals(act) && Boolean.TRUE.equals(target.getIsMandatory())) {
            throw new InvalidOrderException("CWF_MANDATORY_STEP", "Mandatory workflow step cannot be skipped: " + target.getStepName());
        }
        if (Set.of("COMPLETED", "REJECTED", "SKIPPED").contains(target.getStepStatus())) {
            throw new InvalidOrderException("CWF_STEP_FINALIZED", "Workflow step already finalized: " + target.getStepStatus());
        }
        // Enforce sequential order for prior mandatory steps
        boolean priorUnresolved = steps.stream()
                .filter(s -> s.getStepOrder() < target.getStepOrder() && Boolean.TRUE.equals(s.getIsMandatory()))
                .anyMatch(s -> !"COMPLETED".equals(s.getStepStatus()));
        if (priorUnresolved && "COMPLETE".equals(act)) {
            throw new InvalidOrderException("CWF_OUT_OF_ORDER", "Prior mandatory workflow steps must be completed first");
        }

        Timestamp ts = now();
        target.setStepStatus(switch (act) {
            case "COMPLETE" -> "COMPLETED";
            case "REJECT" -> "REJECTED";
            default -> "SKIPPED";
        });
        target.setRemarks(remarks);
        target.setCompletedAt(ts);
        target.setCompletedBy(actor == null || actor.isBlank() ? "system" : actor);
        target.setUpdatedBy(ACTOR);
        target.setUpdatedDatetime(ts);
        stepRepo.save(target);

        // Auto-promote next PENDING step to IN_PROGRESS unless rejected
        if (!"REJECT".equals(act)) {
            steps.stream()
                    .filter(s -> s.getStepOrder() > target.getStepOrder() && "PENDING".equals(s.getStepStatus()))
                    .min(Comparator.comparingInt(OrderWorkflowStep::getStepOrder))
                    .ifPresent(next -> {
                        next.setStepStatus("IN_PROGRESS");
                        next.setUpdatedBy(ACTOR);
                        next.setUpdatedDatetime(ts);
                        stepRepo.save(next);
                    });
        }
        return stepRepo.findByOrderIdOrderByStepOrderAsc(orderId).stream()
                .map(this::toWorkflowStepDto).toList();
    }

    // ---- External Orders & Investigations -----------------------------------

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listExternalOrders(long orderId) {
        orderService.get(orderId);
        return externalRepo.findByOrderIdOrderByIdAsc(orderId).stream()
                .map(this::toExternalOrderDto).toList();
    }

    @Transactional
    public Map<String, Object> createExternalOrder(long orderId, JsonNode body) {
        requireBody(body);
        ClinicalOrder order = orderService.get(orderId);
        String labName = requireText(body, "externalLabName");
        String testName = requireText(body, "testName");

        ExternalOrderDetail ext = new ExternalOrderDetail();
        ext.setId(externalRepo.nextId());
        ext.setOrderId(orderId);
        ext.setPatientId(order.getPatientId());
        ext.setOpdIpd(order.getAdmissionId() != null ? (short) 2 : (short) 1);
        ext.setOpdIpdId(order.getAdmissionId() != null ? order.getAdmissionId() : order.getEncounterId());
        ext.setServiceId(optionalLong(body, "serviceId"));
        ext.setSpecializationId(optionalLong(body, "specializationId"));
        ext.setExternalLabName(labName);
        ext.setExternalLabCode(optionalText(body, "externalLabCode"));
        ext.setTestName(testName);
        ext.setTestCode(optionalText(body, "testCode"));
        ext.setSampleType(optionalText(body, "sampleType"));
        ext.setInstructions(optionalText(body, "instructions"));
        Timestamp ts = now();
        ext.setOrderDate(ts);
        ext.setDocStatus(validateExternalStatus(optionalText(body, "status")));
        ext.setAddedBy(ACTOR); ext.setAddedDatetime(ts);
        ext.setUpdatedBy(ACTOR); ext.setUpdatedDatetime(ts);
        ext.setActiveFlag(true);
        return toExternalOrderDto(externalRepo.save(ext));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listInvestigations(long orderId) {
        ClinicalOrder order = orderService.get(orderId);
        List<Map<String, Object>> out = new ArrayList<>();
        if (order.getItems() == null) return out;
        for (OrderItem item : order.getItems()) {
            if ("LAB".equalsIgnoreCase(item.getItemType()) || "RADIOLOGY".equalsIgnoreCase(item.getItemType())) {
                Map<String, Object> inv = new LinkedHashMap<>();
                inv.put("id", item.getLineNo());
                inv.put("orderId", order.getOrderId());
                inv.put("serviceId", item.getItemId());
                inv.put("serviceName", item.getServiceName());
                inv.put("status", statusLabel(order.getStatusCode()));
                inv.put("priority", "ROUTINE");
                inv.put("orderedBy", String.valueOf(order.getPrescriberId()));
                inv.put("orderedAt", order.getAddedDatetime() != null ? order.getAddedDatetime().toInstant().toString() : null);
                out.add(inv);
            }
        }
        return out;
    }

    @Transactional
    public ClinicalOrder updateOrderStatus(long orderId, String status) {
        if (status == null || status.isBlank()) {
            throw new InvalidOrderException("BEXA003", "status is required");
        }
        String norm = status.trim().toUpperCase(Locale.ROOT);
        if ("CANCELLED".equals(norm)) {
            return orderService.cancel(orderId);
        }
        // Return current order for non-cancellation workflow states
        return orderService.get(orderId);
    }

    // ---- Internal helpers ---------------------------------------------------

    private List<OrderWorkflowStep> instantiateWorkflowStepsIfConfigured(long orderId, String serviceType) {
        List<CwfDefinition> defs = cwfRepo.findByServiceTypeAndDocStatus(serviceType, "ACTIVE");
        if (defs.isEmpty()) return List.of();
        List<Map<String, Object>> stepDefs = parseMapList(defs.get(0).getStepsJson());
        List<OrderWorkflowStep> created = new ArrayList<>();
        Timestamp ts = now();
        int idx = 0;
        for (Map<String, Object> sd : stepDefs) {
            OrderWorkflowStep s = new OrderWorkflowStep();
            s.setId(stepRepo.nextId());
            s.setOrderId(orderId);
            s.setStepId(sd.get("stepId") != null ? Long.parseLong(String.valueOf(sd.get("stepId"))) : (long) (idx + 1));
            s.setStepName(String.valueOf(sd.getOrDefault("stepName", "Step " + (idx + 1))));
            s.setStepOrder(sd.get("stepOrder") != null ? Integer.parseInt(String.valueOf(sd.get("stepOrder"))) : idx);
            s.setRole(String.valueOf(sd.getOrDefault("role", "DOCTOR")));
            s.setIsMandatory(sd.get("isMandatory") == null || Boolean.parseBoolean(String.valueOf(sd.get("isMandatory"))));
            s.setStepStatus(idx == 0 ? "IN_PROGRESS" : "PENDING");
            s.setAddedBy(ACTOR); s.setAddedDatetime(ts);
            s.setUpdatedBy(ACTOR); s.setUpdatedDatetime(ts);
            created.add(stepRepo.save(s));
            idx++;
        }
        return created;
    }

    private OrderSet loadOrderSet(long id) {
        return orderSetRepo.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("NOT_FOUND", "Order set not found: " + id));
    }

    private CwfDefinition loadCwf(long id) {
        return cwfRepo.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("NOT_FOUND", "CWF definition not found: " + id));
    }

    private ScwfDefinition loadScwf(long id) {
        return scwfRepo.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("NOT_FOUND", "SCWF definition not found: " + id));
    }

    private Map<String, Object> toOrderSetDto(OrderSet os) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", os.getId());
        m.put("code", os.getCode());
        m.put("name", os.getName());
        m.put("category", os.getCategory());
        m.put("description", os.getDescription());
        m.put("diagnosisId", os.getDiagnosisId());
        m.put("items", parseMapList(os.getItemsJson()));
        m.put("status", os.getDocStatus());
        m.put("createdAt", os.getAddedDatetime() != null ? os.getAddedDatetime().toInstant().toString() : null);
        m.put("updatedAt", os.getUpdatedDatetime() != null ? os.getUpdatedDatetime().toInstant().toString() : null);
        return m;
    }

    private Map<String, Object> toCwfDto(CwfDefinition d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("cwfId", d.getCwfId());
        m.put("cwfName", d.getCwfName());
        m.put("serviceType", d.getServiceType());
        m.put("specialityId", d.getSpecialityId());
        m.put("diagnosisId", d.getDiagnosisId());
        m.put("steps", parseMapList(d.getStepsJson()));
        m.put("status", d.getDocStatus());
        return m;
    }

    private Map<String, Object> toScwfDto(ScwfDefinition d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("scwfId", d.getScwfId());
        m.put("scwfName", d.getScwfName());
        m.put("serviceType", d.getServiceType());
        m.put("condition", d.getConditionExpr());
        m.put("steps", parseMapList(d.getStepsJson()));
        m.put("status", d.getDocStatus());
        return m;
    }

    private Map<String, Object> toWorkflowStepDto(OrderWorkflowStep s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("stepId", s.getStepId());
        m.put("stepName", s.getStepName());
        m.put("stepOrder", s.getStepOrder());
        m.put("role", s.getRole());
        m.put("isMandatory", s.getIsMandatory());
        m.put("status", s.getStepStatus());
        m.put("assignedTo", s.getAssignedTo());
        m.put("completedAt", s.getCompletedAt() != null ? s.getCompletedAt().toInstant().toString() : null);
        m.put("completedBy", s.getCompletedBy());
        m.put("remarks", s.getRemarks());
        return m;
    }

    private Map<String, Object> toExternalOrderDto(ExternalOrderDetail e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("orderId", e.getOrderId());
        m.put("externalLabName", e.getExternalLabName());
        m.put("externalLabCode", e.getExternalLabCode());
        m.put("testName", e.getTestName());
        m.put("testCode", e.getTestCode());
        m.put("sampleType", e.getSampleType());
        m.put("instructions", e.getInstructions());
        m.put("status", e.getDocStatus());
        m.put("createdAt", e.getAddedDatetime() != null ? e.getAddedDatetime().toInstant().toString() : null);
        return m;
    }

    private static String mapToOrderItemType(String serviceType) {
        if (serviceType == null) return "NURSING";
        return switch (serviceType.trim().toUpperCase(Locale.ROOT)) {
            case "LAB" -> "LAB";
            case "RADIOLOGY" -> "RADIOLOGY";
            case "CONSULT", "CONSULTATION" -> "CONSULTATION";
            default -> "NURSING";
        };
    }

    private static String mapOrderTypeToCwfType(String itemType) {
        if ("CONSULTATION".equalsIgnoreCase(itemType)) return "CONSULT";
        return itemType == null ? "LAB" : itemType.toUpperCase(Locale.ROOT);
    }

    private static String statusLabel(Short code) {
        if (code == null) return "PENDING";
        return switch (code) {
            case 1 -> "INITIATED";
            case 2 -> "CONFIRMED";
            case 3 -> "CANCELLED";
            case 4 -> "FAILED";
            default -> String.valueOf(code);
        };
    }

    private JsonNode requireSteps(JsonNode body) {
        JsonNode steps = body.path("steps");
        if (!steps.isArray() || steps.isEmpty()) {
            throw new InvalidOrderException("BEXA003", "At least one workflow step is required");
        }
        for (JsonNode step : steps) {
            String role = step.path("role").asText("").trim().toUpperCase(Locale.ROOT);
            if (!WORKFLOW_ROLES.contains(role)) {
                throw new InvalidOrderException("BEXA003", "Invalid step role: " + role);
            }
        }
        return steps;
    }

    private String toJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new InvalidOrderException("BEXA003", "Invalid JSON payload");
        }
    }

    private List<Map<String, Object>> parseMapList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private static void requireBody(JsonNode body) {
        if (body == null || body.isNull()) throw new InvalidOrderException("BEXA003", "Request body is required");
    }

    private static String requireText(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull() || v.asText().isBlank()) {
            throw new InvalidOrderException("BEXA003", field + " is required");
        }
        return v.asText().trim();
    }

    private static String optionalText(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull()) return null;
        String s = v.asText().trim();
        return s.isEmpty() ? null : s;
    }

    private static long requirePositiveLong(JsonNode body, String field) {
        JsonNode v = body.path(field);
        if (v.isMissingNode() || v.isNull() || v.asLong(0L) <= 0L) {
            throw new InvalidOrderException("BEXA003", field + " must be positive");
        }
        return v.asLong();
    }

    private static Long optionalLong(JsonNode body, String field) {
        JsonNode v = body.path(field);
        return (v.isMissingNode() || v.isNull() || v.asLong(0L) <= 0L) ? null : v.asLong();
    }

    private static String validateServiceType(String st) {
        String norm = st.trim().toUpperCase(Locale.ROOT);
        if (!SERVICE_TYPES.contains(norm)) {
            throw new InvalidOrderException("BEXA003", "Invalid serviceType/category: " + st);
        }
        return norm;
    }

    private static String validateDocStatus(String s) {
        if (s == null || s.isBlank()) return "ACTIVE";
        String norm = s.trim().toUpperCase(Locale.ROOT);
        if (!"ACTIVE".equals(norm) && !"INACTIVE".equals(norm)) {
            throw new InvalidOrderException("BEXA003", "status must be ACTIVE or INACTIVE");
        }
        return norm;
    }

    private static String validateExternalStatus(String s) {
        if (s == null || s.isBlank()) return "PENDING";
        String norm = s.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PENDING", "SENT", "RECEIVED", "CANCELLED").contains(norm)) {
            throw new InvalidOrderException("BEXA003", "Invalid external order status: " + s);
        }
        return norm;
    }

    private static Timestamp now() {
        return Timestamp.from(Instant.now());
    }
}
