package com.hims.ot.api;

import com.hims.ot.application.OtScheduleService;
import com.hims.ot.domain.model.OtSchedule;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * M12 OT UI route compatibility: /api/v1/ot/rooms, /api/v1/ot/staff-schedule/rooms,
 * and PATCH /api/v1/ot/schedules/{id}/status.
 */
@RestController
@RequestMapping("/api/v1/ot")
public class OtCompatController {

    private final OtScheduleService scheduleService;

    public OtCompatController(OtScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @GetMapping({"/rooms", "/staff-schedule/rooms"})
    public List<Map<String, Object>> rooms() {
        return List.of(
                Map.of("id", 1, "code", "OT-1", "name", "General Surgery OT 1", "status", "AVAILABLE"),
                Map.of("id", 2, "code", "OT-2", "name", "Orthopedic OT 2", "status", "AVAILABLE"),
                Map.of("id", 3, "code", "OT-3", "name", "Obstetrics & Gynecology OT 3", "status", "AVAILABLE"),
                Map.of("id", 4, "code", "OT-4", "name", "Emergency / Trauma OT 4", "status", "AVAILABLE")
        );
    }

    @PatchMapping("/schedules/{id}/status")
    public OtSchedule patchScheduleStatus(@PathVariable long id, @RequestBody Map<String, Object> body) {
        String raw = body == null || body.get("status") == null ? "" : String.valueOf(body.get("status")).trim().toUpperCase(Locale.ROOT);
        return switch (raw) {
            case "IN_PROGRESS", "STARTED", "2" -> scheduleService.start(id);
            case "COMPLETED", "DONE", "3" -> scheduleService.complete(id);
            case "CANCELLED", "4" -> scheduleService.cancel(id);
            default -> scheduleService.get(id);
        };
    }
}
