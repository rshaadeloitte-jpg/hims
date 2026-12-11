package com.hims.kiosk.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.appointment.application.AppointmentService;
import com.hims.kiosk.application.KioskService;
import com.hims.kiosk.domain.model.KioskRegistration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * M31 Kiosk UI route compatibility: /api/v1/kiosk/self-register,
 * /api/v1/kiosk/doctors, and /api/v1/kiosk/slots.
 */
@RestController
@RequestMapping("/api/v1/kiosk")
public class KioskCompatController {

    private final KioskService kioskService;
    private final AppointmentService appointmentService;
    private final JdbcTemplate jdbc;

    @Autowired
    public KioskCompatController(
            KioskService kioskService,
            @Autowired(required = false) AppointmentService appointmentService,
            @Autowired(required = false) JdbcTemplate jdbc) {
        this.kioskService = kioskService;
        this.appointmentService = appointmentService;
        this.jdbc = jdbc;
    }

    @PostMapping("/self-register")
    public ResponseEntity<KioskRegistration> selfRegister(
            @RequestBody JsonNode body,
            @RequestParam(required = false) Long unitId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(kioskService.register(body, unitId));
    }

    @GetMapping("/doctors")
    public List<Map<String, Object>> doctors(@RequestParam(required = false) Long departmentId) {
        if (jdbc == null) return List.of();
        if (departmentId != null) {
            return jdbc.queryForList("""
                    SELECT DISTINCT doctor_id AS id, department_id, slot_duration_min
                    FROM ihms_appointment.t_doctor_schedule
                    WHERE department_id = ? AND status = TRUE
                    ORDER BY doctor_id
                    """, departmentId);
        }
        return jdbc.queryForList("""
                SELECT DISTINCT doctor_id AS id, department_id, slot_duration_min
                FROM ihms_appointment.t_doctor_schedule
                WHERE status = TRUE
                ORDER BY doctor_id
                """);
    }

    @GetMapping("/slots")
    public List<Map<String, Object>> slots(
            @RequestParam Long doctorId,
            @RequestParam(required = false) String date) {
        if (appointmentService == null) return List.of();
        LocalDate d = (date == null || date.isBlank()) ? LocalDate.now() : LocalDate.parse(date.trim().substring(0, 10));
        return appointmentService.findSlots(doctorId, d);
    }
}
