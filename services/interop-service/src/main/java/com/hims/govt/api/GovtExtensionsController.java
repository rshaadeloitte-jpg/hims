package com.hims.govt.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.govt.application.exceptions.GovtNotFoundException;
import com.hims.govt.application.exceptions.InvalidGovtRequestException;
import com.hims.govt.domain.model.EjsIncentive;
import com.hims.govt.domain.repository.EjsIncentiveRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * M36 EJS checklists & incentive detail + M37 Aasmaan devices & workload endpoints.
 */
@RestController
@RequestMapping("/api/v1")
public class GovtExtensionsController {

    private static final Set<String> CHECKLIST_TYPES = Set.of("ANC", "PNC", "CHILD_CARE", "IMMUNIZATION", "GENERAL");

    private final EjsIncentiveRepository incentiveRepo;
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public GovtExtensionsController(EjsIncentiveRepository incentiveRepo, JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.incentiveRepo = incentiveRepo;
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/ejs/incentives/{id}")
    public EjsIncentive getIncentive(@PathVariable long id) {
        return incentiveRepo.findById(id)
                .orElseThrow(() -> new GovtNotFoundException("NOT_FOUND", "Incentive not found: " + id));
    }

    @GetMapping("/ejs/checklists")
    public List<Map<String, Object>> listChecklists(@RequestParam(required = false) Long ashaId) {
        if (ashaId != null) {
            return jdbc.queryForList("""
                    SELECT id, asha_id, beneficiary_id, checklist_type, responses_json, submitted_at, remarks
                    FROM ihms_govt.t_ejs_checklist_submission
                    WHERE asha_id = ?
                    ORDER BY submitted_at DESC LIMIT 200
                    """, ashaId);
        }
        return jdbc.queryForList("""
                SELECT id, asha_id, beneficiary_id, checklist_type, responses_json, submitted_at, remarks
                FROM ihms_govt.t_ejs_checklist_submission
                ORDER BY submitted_at DESC LIMIT 200
                """);
    }

    @PostMapping("/ejs/checklists")
    public ResponseEntity<Map<String, Object>> submitChecklist(@RequestBody JsonNode body) {
        if (body == null || body.path("ashaId").asLong(0L) <= 0L) {
            throw new InvalidGovtRequestException("BEXA003", "ashaId is required");
        }
        String type = body.path("checklistType").asText("GENERAL").trim().toUpperCase(Locale.ROOT);
        if (!CHECKLIST_TYPES.contains(type)) {
            throw new InvalidGovtRequestException("BEXA003", "Invalid checklistType: " + type);
        }
        Long id = jdbc.queryForObject("SELECT nextval('ihms_govt.t_ejs_checklist_seq')", Long.class);
        Long ashaId = body.path("ashaId").asLong();
        Long beneficiaryId = body.hasNonNull("beneficiaryId") ? body.path("beneficiaryId").asLong() : null;
        String responses = body.has("responses") ? body.path("responses").toString() : "{}";
        String remarks = body.path("remarks").asText(null);
        Timestamp now = Timestamp.from(Instant.now());
        jdbc.update("""
                INSERT INTO ihms_govt.t_ejs_checklist_submission
                    (id, asha_id, beneficiary_id, checklist_type, responses_json, submitted_at, remarks)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, id, ashaId, beneficiaryId, type, responses, now, remarks);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", id);
        out.put("ashaId", ashaId);
        out.put("beneficiaryId", beneficiaryId);
        out.put("checklistType", type);
        out.put("submittedAt", now.toInstant().toString());
        out.put("remarks", remarks);
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }

    @GetMapping("/aasmaan/devices")
    public List<Map<String, Object>> listDevices() {
        return jdbc.queryForList("""
                SELECT device_id, device_code, device_name, facility_id, device_type,
                       assigned_worker, last_sync_at, doc_status
                FROM ihms_govt.t_aasmaan_device
                ORDER BY device_id DESC
                """);
    }

    @PostMapping("/aasmaan/devices")
    public ResponseEntity<Map<String, Object>> registerDevice(@RequestBody JsonNode body) {
        if (body == null || body.path("deviceCode").asText("").isBlank() || body.path("deviceName").asText("").isBlank()) {
            throw new InvalidGovtRequestException("BEXA003", "deviceCode and deviceName are required");
        }
        Long id = jdbc.queryForObject("SELECT nextval('ihms_govt.t_aasmaan_device_seq')", Long.class);
        String code = body.path("deviceCode").asText().trim();
        String name = body.path("deviceName").asText().trim();
        Long facilityId = body.hasNonNull("facilityId") ? body.path("facilityId").asLong() : null;
        String type = body.path("deviceType").asText("TABLET").trim();
        String worker = body.path("assignedWorker").asText(null);
        Timestamp now = Timestamp.from(Instant.now());
        jdbc.update("""
                INSERT INTO ihms_govt.t_aasmaan_device
                    (device_id, device_code, device_name, facility_id, device_type, assigned_worker, last_sync_at, doc_status, added_datetime)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?)
                """, id, code, name, facilityId, type, worker, now, now);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("deviceId", id);
        out.put("deviceCode", code);
        out.put("deviceName", name);
        out.put("facilityId", facilityId);
        out.put("deviceType", type);
        out.put("assignedWorker", worker);
        out.put("status", "ACTIVE");
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }

    @GetMapping("/aasmaan/workload")
    public Map<String, Object> workload() {
        Long open = jdbc.queryForObject("SELECT COUNT(*) FROM ihms_govt.t_aasmaan_case WHERE status_code = 1", Long.class);
        Long inProgress = jdbc.queryForObject("SELECT COUNT(*) FROM ihms_govt.t_aasmaan_case WHERE status_code = 2", Long.class);
        Long closed = jdbc.queryForObject("SELECT COUNT(*) FROM ihms_govt.t_aasmaan_case WHERE status_code = 3", Long.class);
        Long activeDevices = jdbc.queryForObject("SELECT COUNT(*) FROM ihms_govt.t_aasmaan_device WHERE doc_status = 'ACTIVE'", Long.class);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("openCases", open == null ? 0L : open);
        out.put("inProgressCases", inProgress == null ? 0L : inProgress);
        out.put("closedCases", closed == null ? 0L : closed);
        out.put("activeDevices", activeDevices == null ? 0L : activeDevices);
        return out;
    }
}
