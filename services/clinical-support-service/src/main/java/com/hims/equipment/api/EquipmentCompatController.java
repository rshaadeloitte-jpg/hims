package com.hims.equipment.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.equipment.application.exceptions.EquipmentNotFoundException;
import com.hims.equipment.domain.model.EqpPmSchedule;
import com.hims.equipment.domain.model.Equipment;
import com.hims.equipment.domain.model.EquipmentComplaint;
import com.hims.equipment.domain.repository.EqpPmScheduleRepository;
import com.hims.equipment.domain.repository.EquipmentComplaintRepository;
import com.hims.equipment.domain.repository.EquipmentRepository;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Locale;

/**
 * M20 Equipment UI route compatibility: PATCH /equipment/{id}/status,
 * PATCH /equipment/complaints/{id}/status, and GET /equipment/pm-schedules/{id}.
 */
@RestController
@RequestMapping("/api/v1/equipment")
public class EquipmentCompatController {

    private final EquipmentRepository equipmentRepo;
    private final EquipmentComplaintRepository complaintRepo;
    private final EqpPmScheduleRepository pmRepo;

    public EquipmentCompatController(
            EquipmentRepository equipmentRepo,
            EquipmentComplaintRepository complaintRepo,
            EqpPmScheduleRepository pmRepo) {
        this.equipmentRepo = equipmentRepo;
        this.complaintRepo = complaintRepo;
        this.pmRepo = pmRepo;
    }

    @PatchMapping("/{id}/status")
    public Equipment patchEquipmentStatus(@PathVariable long id, @RequestBody JsonNode body) {
        Equipment eq = equipmentRepo.findById(id)
                .orElseThrow(() -> new EquipmentNotFoundException("NOT_FOUND", "Equipment not found: " + id));
        String raw = body == null ? "" : body.path("status").asText(body.path("workingStatus").asText("")).trim().toUpperCase(Locale.ROOT);
        long statusVal = switch (raw) {
            case "WORKING", "ACTIVE", "1" -> 1L;
            case "UNDER_MAINTENANCE", "MAINTENANCE", "2" -> 2L;
            case "CONDEMNED", "SCRAPPED", "INACTIVE", "3" -> 3L;
            default -> {
                try { yield Long.parseLong(raw); } catch (NumberFormatException e) { yield 1L; }
            }
        };
        eq.setWorkingStatus(statusVal);
        eq.setUpdatedDatetime(Timestamp.from(Instant.now()));
        return equipmentRepo.save(eq);
    }

    @PatchMapping("/complaints/{id}/status")
    public EquipmentComplaint patchComplaintStatus(@PathVariable long id, @RequestBody JsonNode body) {
        EquipmentComplaint c = complaintRepo.findById(id)
                .orElseThrow(() -> new EquipmentNotFoundException("NOT_FOUND", "Complaint not found: " + id));
        String raw = body == null ? "" : body.path("status").asText("").trim().toUpperCase(Locale.ROOT);
        long code = switch (raw) {
            case "OPEN", "1" -> 1L;
            case "IN_PROGRESS", "ASSIGNED", "2" -> 2L;
            case "RESOLVED", "CLOSED", "3" -> 3L;
            default -> {
                try { yield Long.parseLong(raw); } catch (NumberFormatException e) { yield 1L; }
            }
        };
        c.setComplaintStatus(code);
        if (code == 3L) c.setResolvedDate(Timestamp.from(Instant.now()));
        c.setUpdatedDatetime(Timestamp.from(Instant.now()));
        return complaintRepo.save(c);
    }

    @GetMapping("/pm-schedules/{id}")
    public EqpPmSchedule getPmSchedule(@PathVariable long id) {
        return pmRepo.findById(id)
                .orElseThrow(() -> new EquipmentNotFoundException("NOT_FOUND", "PM schedule not found: " + id));
    }
}
