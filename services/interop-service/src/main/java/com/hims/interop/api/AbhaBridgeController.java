package com.hims.interop.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.interop.application.AbhaService;
import com.hims.interop.application.exceptions.InvalidRequestException;
import com.hims.interop.domain.model.AbhaLink;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * M38 ABHA OP/Patient bridge controller (/api/v1/abha/*):
 * backs the frontend OP & Patient ABHA enrollment, OTP verify, QR scan,
 * address verify, and confirm-link flows using AbhaService persistence.
 */
@RestController
@RequestMapping("/api/v1/abha")
public class AbhaBridgeController {

    private final AbhaService abhaService;
    private final ObjectMapper objectMapper;

    public AbhaBridgeController(AbhaService abhaService, ObjectMapper objectMapper) {
        this.abhaService = abhaService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/{patientId}")
    public ResponseEntity<Map<String, Object>> getByPatient(@PathVariable long patientId) {
        List<AbhaLink> links = abhaService.findByPatient(patientId);
        if (links.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("errorCode", "NOT_FOUND", "message", "No ABHA enrolment for patient " + patientId));
        }
        return ResponseEntity.ok(toDto(links.get(0)));
    }

    @PostMapping("/enroll")
    public ResponseEntity<Map<String, Object>> enroll(@RequestBody JsonNode body) {
        if (body == null || body.path("patientId").asLong(0L) <= 0L) {
            throw new InvalidRequestException("BEXA003", "patientId is required");
        }
        long patientId = body.path("patientId").asLong();
        String abhaAddress = body.path("abhaAddress").asText("");
        if (abhaAddress.isBlank()) {
            abhaAddress = "pat" + patientId + "@sbx";
        }
        String healthId = body.path("abhaNumber").asText(body.path("healthIdNumber").asText(null));
        String txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 12);
        AbhaLink created = abhaService.createLink(abhaAddress, healthId, patientId, txnId);
        Map<String, Object> out = toDto(created);
        out.put("status", "PENDING_OTP");
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }

    @PostMapping("/enroll/{id}/verify-otp")
    public Map<String, Object> verifyOtp(@PathVariable long id, @RequestBody JsonNode body) {
        String otp = body == null ? "" : body.path("otp").asText("").trim();
        if (otp.length() < 6) {
            throw new InvalidRequestException("BEXA003", "OTP must be at least 6 digits");
        }
        AbhaLink verified = abhaService.verifyLink(id, body.path("healthIdNumber").asText(null));
        Map<String, Object> out = toDto(verified);
        out.put("status", "OTP_VERIFIED");
        return out;
    }

    @PostMapping("/scan")
    public Map<String, Object> scanQr(@RequestBody JsonNode body) {
        String qr = body == null ? "" : body.path("qrPayload").asText("").trim();
        if (qr.isBlank()) {
            throw new InvalidRequestException("BEXA003", "qrPayload is required");
        }
        String abhaAddress = qr;
        String abhaNumber = null;
        String name = null;
        try {
            JsonNode parsed = objectMapper.readTree(qr);
            if (parsed.isObject()) {
                abhaAddress = parsed.path("phr").asText(parsed.path("abhaAddress").asText(parsed.path("hid").asText(qr)));
                abhaNumber = parsed.path("hidn").asText(parsed.path("abhaNumber").asText(null));
                name = parsed.path("name").asText(null);
            }
        } catch (Exception ignored) {
            // plain string QR payload
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("abhaAddress", abhaAddress);
        out.put("abhaNumber", abhaNumber);
        out.put("name", name);
        out.put("status", "OTP_VERIFIED");
        out.put("scannedAt", Instant.now().toString());
        return out;
    }

    @PostMapping("/verify")
    public Map<String, Object> verifyAbha(@RequestBody JsonNode body) {
        String abhaNumber = body == null ? "" : body.path("abhaNumber").asText(body.path("healthIdNumber").asText("")).trim();
        String abhaAddress = body == null ? "" : body.path("abhaAddress").asText("").trim();
        if (abhaNumber.isBlank() && abhaAddress.isBlank()) {
            throw new InvalidRequestException("BEXA003", "abhaNumber or abhaAddress is required");
        }
        String digits = abhaNumber.replaceAll("[^0-9]", "");
        boolean valid = (!digits.isEmpty() && digits.length() == 14) || abhaAddress.contains("@");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("valid", valid);
        out.put("abhaNumber", abhaNumber);
        out.put("abhaAddress", abhaAddress.isBlank() && valid ? digits + "@abdm" : abhaAddress);
        out.put("verifiedAt", Instant.now().toString());
        return out;
    }

    @PostMapping("/{patientId}/confirm-link")
    public Map<String, Object> confirmLink(@PathVariable long patientId, @RequestBody JsonNode body) {
        String abhaAddress = body == null ? "" : body.path("abhaAddress").asText("").trim();
        if (abhaAddress.isBlank()) {
            throw new InvalidRequestException("BEXA003", "abhaAddress is required");
        }
        String healthId = body.path("abhaNumber").asText(body.path("healthIdNumber").asText(null));
        List<AbhaLink> existing = abhaService.findByPatient(patientId);
        AbhaLink link = existing.isEmpty()
                ? abhaService.createLink(abhaAddress, healthId, patientId, "LINK-" + UUID.randomUUID().toString().substring(0, 10))
                : existing.get(0);
        if (link.getLinkStatus() == null || link.getLinkStatus() == AbhaLink.STATUS_PENDING_VERIFY) {
            link = abhaService.verifyLink(link.getId(), healthId);
        }
        Map<String, Object> out = toDto(link);
        out.put("status", "LINKED");
        return out;
    }

    private Map<String, Object> toDto(AbhaLink l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("patientId", l.getPatientId());
        m.put("abhaAddress", l.getAbhaAddress());
        m.put("abhaNumber", l.getHealthIdNumber());
        m.put("txnId", l.getTxnId());
        m.put("status", switch (l.getLinkStatus() == null ? 1 : l.getLinkStatus()) {
            case 2 -> "LINKED";
            case 3 -> "DELINKED";
            case 4 -> "REVOKED";
            default -> "PENDING_OTP";
        });
        m.put("linkedAt", l.getVerifiedAt() != null ? l.getVerifiedAt().toInstant().toString() : null);
        return m;
    }
}
