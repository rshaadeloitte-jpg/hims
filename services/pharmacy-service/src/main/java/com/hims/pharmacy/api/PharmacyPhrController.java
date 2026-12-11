package com.hims.pharmacy.api;

import com.hims.pharmacy.infrastructure.eventbus.PgEventBus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * M07 Pharmacy ABDM PHR push trigger: enqueues a PharmacyPhrPushRequested
 * event onto the event bus so interop-service transmits the prescription
 * bundle to the patient's ABHA PHR locker (feature-flagged).
 */
@RestController
@RequestMapping("/api/v1/pharmacy/prescriptions")
public class PharmacyPhrController {

    private final PgEventBus eventBus;
    private final String interopTopic;

    @Autowired
    public PharmacyPhrController(
            @Autowired(required = false) PgEventBus eventBus,
            @Value("${app.eventbus.topic.abdm-events:ihms.abdm.events}") String interopTopic) {
        this.eventBus = eventBus;
        this.interopTopic = interopTopic;
    }

    @PostMapping("/{prescriptionId}/phr-push")
    public ResponseEntity<Map<String, Object>> pushToPhr(
            @PathVariable long prescriptionId,
            @RequestBody(required = false) Map<String, Object> body) {
        String eventId = UUID.randomUUID().toString();
        String abhaAddress = body != null && body.get("abhaAddress") != null
                ? String.valueOf(body.get("abhaAddress")) : null;
        Long patientId = body != null && body.get("patientId") instanceof Number n ? n.longValue() : null;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("prescriptionId", prescriptionId);
        payload.put("patientId", patientId);
        payload.put("abhaAddress", abhaAddress);
        payload.put("requestedAt", Instant.now().toString());

        if (eventBus != null) {
            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("eventId", eventId);
            envelope.put("eventType", "PharmacyPhrPushRequested");
            envelope.put("version", 1);
            envelope.put("occurredAt", Instant.now().toString());
            envelope.put("producerService", "pharmacy-service");
            envelope.put("entityId", String.valueOf(prescriptionId));
            envelope.put("partitionKey", String.valueOf(patientId != null ? patientId : prescriptionId));
            envelope.put("idempotencyKey", "phr-" + prescriptionId);
            envelope.put("payload", payload);
            eventBus.send(interopTopic, String.valueOf(prescriptionId), envelope);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "QUEUED");
        response.put("eventId", eventId);
        response.put("prescriptionId", prescriptionId);
        response.put("abhaAddress", abhaAddress);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
