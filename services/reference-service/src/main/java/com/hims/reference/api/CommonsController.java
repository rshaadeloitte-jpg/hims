package com.hims.reference.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.reference.application.CommonsService;
import com.hims.reference.domain.model.AppConfig;
import com.hims.reference.domain.model.AuditLog;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/commons")
public class CommonsController {
    private final CommonsService service;
    public CommonsController(CommonsService service) { this.service = service; }

    @PutMapping("/config")
    public AppConfig setConfig(@RequestParam(required = false) Long unitId, @RequestBody JsonNode body) {
        return service.setConfig(unitId,
                body.path("key").asText(),
                body.path("value").isMissingNode() || body.path("value").isNull() ? null : body.path("value").asText(),
                body.path("description").isMissingNode() || body.path("description").isNull() ? null : body.path("description").asText());
    }
    @GetMapping("/config/{key}")
    public Map<String, String> getConfig(@PathVariable String key, @RequestParam(required = false) Long unitId) {
        return Map.of("key", key, "value", service.getConfig(unitId, key) == null ? "" : service.getConfig(unitId, key));
    }
    @GetMapping("/config")
    public List<AppConfig> listConfig(@RequestParam(required = false) Long unitId) {
        return service.listConfig(unitId);
    }

    @PostMapping("/audit")
    public ResponseEntity<AuditLog> recordAudit(@RequestBody JsonNode body, Principal principal) {
        final java.util.Map<String, Object>[] diff = new java.util.Map[]{ null };
        if (body.path("diff").isObject()) {
            java.util.Map<String, Object> m = new java.util.HashMap<>();
            body.path("diff").fields().forEachRemaining(e -> m.put(e.getKey(), e.getValue().asText()));
            diff[0] = m;
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.record(
                body.path("entityType").asText(),
                body.path("entityId").asLong(),
                body.path("action").asText(),
                principal instanceof JwtAuthenticationToken jwt && jwt.getToken().getClaim("uid") instanceof Number uid ? uid.longValue() : null,
                principal.getName(),   // never from the body: an audit actor must not be forgeable
                diff[0]));
    }
    @GetMapping("/audit/by-entity")
    public List<AuditLog> byEntity(@RequestParam String entityType, @RequestParam Long entityId) {
        return service.findByEntity(entityType, entityId);
    }
    @GetMapping("/audit/by-actor/{actorId}")
    public List<AuditLog> byActor(@PathVariable Long actorId) {
        return service.findByActor(actorId);
    }

    @PostMapping("/scan-checkin")
    public Map<String, Object> scanCheckin(@RequestBody JsonNode body) {
        String code = body == null ? "" : body.path("code").asText(body.path("mrn").asText(body.path("barcode").asText(""))).trim();
        if (code.isBlank()) {
            throw new com.hims.reference.application.exceptions.InvalidMasterRequestException("BEXA003", "code/mrn/barcode is required");
        }
        long entityId = body.path("patientId").asLong(0L);
        Long actorId = body.hasNonNull("actorId") ? body.path("actorId").asLong() : 1L;
        String actorUsername = body.path("actorUsername").asText("kiosk-scanner");
        service.record("PATIENT_SCAN_CHECKIN", entityId, "CHECKIN", actorId, actorUsername,
                Map.of("scannedCode", code, "unitId", body.path("unitId").asText("")));
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("checkedIn", true);
        out.put("scannedCode", code);
        out.put("patientId", entityId);
        out.put("checkedInAt", java.time.Instant.now().toString());
        return out;
    }
}
