package com.hims.cssd.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.cssd.application.CssdKitService;
import com.hims.cssd.application.exceptions.InvalidKitRequestException;
import com.hims.cssd.domain.model.Kit;
import com.hims.cssd.domain.repository.KitRepository;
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

/**
 * M11 CSSD Ward Kit Indent flow (/api/v1/cssd/indents) + kit status PATCH (/api/v1/kits/{id}/status).
 */
@RestController
@RequestMapping("/api/v1")
public class CssdIndentController {

    private final CssdKitService kitService;
    private final KitRepository kitRepo;
    private final JdbcTemplate jdbc;

    public CssdIndentController(CssdKitService kitService, KitRepository kitRepo, JdbcTemplate jdbc) {
        this.kitService = kitService;
        this.kitRepo = kitRepo;
        this.jdbc = jdbc;
    }

    @PatchMapping("/kits/{id}/status")
    public Kit updateKitStatus(@PathVariable long id, @RequestBody JsonNode body) {
        Kit kit = kitService.get(id);
        String raw = body == null ? "" : body.path("status").asText("").trim().toUpperCase(Locale.ROOT);
        short code = switch (raw) {
            case "ASSEMBLED", "1" -> Kit.STATUS_ASSEMBLED;
            case "STERILIZING", "2" -> Kit.STATUS_STERILIZING;
            case "STERILE", "3" -> Kit.STATUS_STERILE;
            case "ISSUED", "4" -> Kit.STATUS_ISSUED;
            case "REJECTED", "DIRTY", "RETURNED", "5" -> Kit.STATUS_REJECTED;
            default -> throw new InvalidKitRequestException("BEXA003", "Invalid kit status: " + raw);
        };
        kit.setStatus(code);
        kit.setUpdatedDatetime(Timestamp.from(Instant.now()));
        return kitRepo.save(kit);
    }

    @GetMapping("/cssd/indents")
    public List<Map<String, Object>> listIndents(@RequestParam(required = false) String status) {
        if (status != null && !status.isBlank()) {
            return jdbc.queryForList("""
                    SELECT indent_id, indent_no, ward_id, kit_id, requested_qty, issued_qty, doc_status, remarks, added_datetime
                    FROM ihms_cssd.t_cssd_indent WHERE doc_status = ? ORDER BY indent_id DESC
                    """, status.trim().toUpperCase(Locale.ROOT));
        }
        return jdbc.queryForList("""
                SELECT indent_id, indent_no, ward_id, kit_id, requested_qty, issued_qty, doc_status, remarks, added_datetime
                FROM ihms_cssd.t_cssd_indent ORDER BY indent_id DESC
                """);
    }

    @PostMapping("/cssd/indents")
    public ResponseEntity<Map<String, Object>> createIndent(@RequestBody JsonNode body) {
        if (body == null || body.path("wardId").asLong(0) <= 0 || body.path("kitId").asLong(0) <= 0) {
            throw new InvalidKitRequestException("BEXA003", "wardId and kitId are required");
        }
        long id = jdbc.queryForObject("SELECT nextval('ihms_cssd.t_cssd_indent_seq')", Long.class);
        long wardId = body.path("wardId").asLong();
        long kitId = body.path("kitId").asLong();
        int qty = Math.max(1, body.path("requestedQty").asInt(1));
        String indentNo = "CSSD-IND-" + String.format("%06d", id);
        String remarks = body.path("remarks").asText(null);
        Timestamp now = Timestamp.from(Instant.now());
        jdbc.update("""
                INSERT INTO ihms_cssd.t_cssd_indent
                    (indent_id, indent_no, ward_id, kit_id, requested_qty, issued_qty, doc_status, remarks, added_by, added_datetime, updated_datetime)
                VALUES (?, ?, ?, ?, ?, 0, 'PENDING', ?, 1, ?, ?)
                """, id, indentNo, wardId, kitId, qty, remarks, now, now);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("indentId", id);
        out.put("indentNo", indentNo);
        out.put("wardId", wardId);
        out.put("kitId", kitId);
        out.put("requestedQty", qty);
        out.put("status", "PENDING");
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }

    @PostMapping("/cssd/indents/{id}/approve")
    public Map<String, Object> approveIndent(@PathVariable long id) {
        return transitionIndent(id, "APPROVED", null);
    }

    @PostMapping("/cssd/indents/{id}/issue")
    public Map<String, Object> issueIndent(@PathVariable long id, @RequestBody(required = false) JsonNode body) {
        Integer qty = (body != null && body.hasNonNull("issuedQty")) ? body.path("issuedQty").asInt() : null;
        return transitionIndent(id, "ISSUED", qty);
    }

    @PostMapping("/cssd/indents/{id}/cancel")
    public Map<String, Object> cancelIndent(@PathVariable long id) {
        return transitionIndent(id, "CANCELLED", null);
    }

    private Map<String, Object> transitionIndent(long id, String targetStatus, Integer issuedQty) {
        Timestamp now = Timestamp.from(Instant.now());
        if (issuedQty != null) {
            jdbc.update("UPDATE ihms_cssd.t_cssd_indent SET doc_status = ?, issued_qty = ?, updated_datetime = ? WHERE indent_id = ?",
                    targetStatus, issuedQty, now, id);
        } else {
            jdbc.update("UPDATE ihms_cssd.t_cssd_indent SET doc_status = ?, updated_datetime = ? WHERE indent_id = ?",
                    targetStatus, now, id);
        }
        return jdbc.queryForMap("""
                SELECT indent_id, indent_no, ward_id, kit_id, requested_qty, issued_qty, doc_status, remarks, updated_datetime
                FROM ihms_cssd.t_cssd_indent WHERE indent_id = ?
                """, id);
    }
}
