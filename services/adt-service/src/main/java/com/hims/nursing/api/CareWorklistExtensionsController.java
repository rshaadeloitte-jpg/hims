package com.hims.nursing.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.nursing.application.CareWorklistExtensionsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * M26 Worklist tasks & Care Plan goals/interventions controller.
 */
@RestController
@RequestMapping("/api/v1")
public class CareWorklistExtensionsController {

    private final CareWorklistExtensionsService service;

    public CareWorklistExtensionsController(CareWorklistExtensionsService service) {
        this.service = service;
    }

    @GetMapping("/nursing/worklist/{admissionId}/tasks")
    public List<Map<String, Object>> tasksByAdmission(@PathVariable long admissionId) {
        return service.tasksByAdmission(admissionId);
    }

    @GetMapping("/nursing/worklist/patient/{patientId}/tasks")
    public List<Map<String, Object>> tasksByPatient(@PathVariable long patientId) {
        return service.tasksByPatient(patientId);
    }

    @PatchMapping("/tasks/{id}/status")
    public Map<String, Object> updateTaskStatus(@PathVariable long id, @RequestBody JsonNode body) {
        String status = body == null ? null : body.path("status").asText(null);
        return service.updateTaskStatus(id, status);
    }

    @GetMapping("/care-plans/{id}")
    public Map<String, Object> getCarePlan(@PathVariable long id) {
        return service.getCarePlanDetail(id);
    }

    @PostMapping("/care-plans/{id}/goals")
    public ResponseEntity<Map<String, Object>> createGoal(@PathVariable long id, @RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createGoal(id, body));
    }

    @PostMapping("/care-plans/{id}/interventions")
    public ResponseEntity<Map<String, Object>> createIntervention(@PathVariable long id, @RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createIntervention(id, body));
    }

    @PatchMapping("/care-plans/goals/{id}/status")
    public Map<String, Object> updateGoalStatus(@PathVariable long id, @RequestBody JsonNode body) {
        String status = body == null ? null : body.path("status").asText(null);
        return service.updateGoalStatus(id, status);
    }

    @PatchMapping("/care-plans/interventions/{id}/status")
    public Map<String, Object> updateInterventionStatus(@PathVariable long id, @RequestBody JsonNode body) {
        String status = body == null ? null : body.path("status").asText(null);
        return service.updateInterventionStatus(id, status);
    }
}
