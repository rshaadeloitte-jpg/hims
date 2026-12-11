package com.hims.ordering.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.ordering.application.ClinicalWorkflowService;
import com.hims.ordering.domain.model.ClinicalOrder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * M08 Clinical Orders extensions controller: Order Sets, CWF, SCWF,
 * runtime workflow steps, External Orders, and Order Investigations.
 */
@RestController
@RequestMapping("/api/v1")
public class ClinicalWorkflowController {

    private final ClinicalWorkflowService service;

    public ClinicalWorkflowController(ClinicalWorkflowService service) {
        this.service = service;
    }

    // ---- Order Sets ---------------------------------------------------------

    @GetMapping("/order-sets")
    public List<Map<String, Object>> listOrderSets() {
        return service.listOrderSets();
    }

    @GetMapping("/order-sets/{id}")
    public Map<String, Object> getOrderSet(@PathVariable long id) {
        return service.getOrderSet(id);
    }

    @PostMapping("/order-sets")
    public ResponseEntity<Map<String, Object>> createOrderSet(@RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOrderSet(body));
    }

    @PutMapping("/order-sets/{id}")
    public Map<String, Object> updateOrderSet(@PathVariable long id, @RequestBody JsonNode body) {
        return service.updateOrderSet(id, body);
    }

    @PostMapping("/order-sets/apply")
    public ResponseEntity<List<ClinicalOrder>> applyOrderSet(@RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.applyOrderSet(body));
    }

    // ---- CWF ----------------------------------------------------------------

    @GetMapping("/cwf")
    public List<Map<String, Object>> listCwf() {
        return service.listCwf();
    }

    @GetMapping("/cwf/{id}")
    public Map<String, Object> getCwf(@PathVariable long id) {
        return service.getCwf(id);
    }

    @PostMapping("/cwf")
    public ResponseEntity<Map<String, Object>> createCwf(@RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createCwf(body));
    }

    @PutMapping("/cwf/{id}")
    public Map<String, Object> updateCwf(@PathVariable long id, @RequestBody JsonNode body) {
        return service.updateCwf(id, body);
    }

    // ---- SCWF ---------------------------------------------------------------

    @GetMapping("/scwf")
    public List<Map<String, Object>> listScwf() {
        return service.listScwf();
    }

    @GetMapping("/scwf/{id}")
    public Map<String, Object> getScwf(@PathVariable long id) {
        return service.getScwf(id);
    }

    @PostMapping("/scwf")
    public ResponseEntity<Map<String, Object>> createScwf(@RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createScwf(body));
    }

    @PutMapping("/scwf/{id}")
    public Map<String, Object> updateScwf(@PathVariable long id, @RequestBody JsonNode body) {
        return service.updateScwf(id, body);
    }

    // ---- Runtime Order Workflow, External Orders & Investigations -----------

    @GetMapping("/orders/{orderId}/workflow")
    public List<Map<String, Object>> getOrderWorkflow(@PathVariable long orderId) {
        return service.getOrderWorkflowSteps(orderId);
    }

    @PostMapping("/orders/{orderId}/workflow/{stepId}/{action}")
    public List<Map<String, Object>> advanceWorkflowStep(
            @PathVariable long orderId,
            @PathVariable long stepId,
            @PathVariable String action,
            @RequestBody(required = false) JsonNode body,
            Authentication auth) {
        String remarks = body == null ? null : body.path("remarks").asText(null);
        String actor = auth == null ? "system" : auth.getName();
        return service.advanceWorkflowStep(orderId, stepId, action, remarks, actor);
    }

    @GetMapping("/orders/{orderId}/external")
    public List<Map<String, Object>> listExternalOrders(@PathVariable long orderId) {
        return service.listExternalOrders(orderId);
    }

    @PostMapping("/orders/{orderId}/external")
    public ResponseEntity<Map<String, Object>> createExternalOrder(
            @PathVariable long orderId, @RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createExternalOrder(orderId, body));
    }

    @GetMapping("/orders/{orderId}/investigations")
    public List<Map<String, Object>> listInvestigations(@PathVariable long orderId) {
        return service.listInvestigations(orderId);
    }

    @PatchMapping("/orders/{id}/status")
    public ClinicalOrder patchStatus(@PathVariable long id, @RequestBody JsonNode body) {
        String status = body == null ? null : body.path("status").asText(null);
        return service.updateOrderStatus(id, status);
    }
}
