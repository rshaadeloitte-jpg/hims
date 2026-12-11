package com.hims.adt.api;

import com.hims.adt.application.AdmissionService;
import com.hims.adt.application.BedAutoChargeJob;
import com.hims.adt.domain.model.Admission;
import com.hims.adt.domain.model.BedAutoChargeLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/adt")
@Tag(name = "ADT Ops (M03)", description = "Census, TID list, death list, daily IPD bed auto-charges")
public class AdtOpsController {

    private final AdmissionService service;
    private final BedAutoChargeJob bedAutoChargeJob;

    @Autowired
    public AdtOpsController(AdmissionService service,
                            @Autowired(required = false) BedAutoChargeJob bedAutoChargeJob) {
        this.service = service;
        this.bedAutoChargeJob = bedAutoChargeJob;
    }

    public AdtOpsController(AdmissionService service) {
        this(service, null);
    }

    @GetMapping("/census")
    @Operation(summary = "Nursing station census (M03)",
            description = "Per-ward bed counts (total/occupied/free/cleaning) + active admissions; iscensus flag respected. Interim unbedded count included.")
    public Map<String, Object> census(@RequestParam(required = false) Long wardId) {
        return service.census(wardId);
    }

    @GetMapping("/tids")
    @Operation(summary = "TID list (M03)",
            description = "Admissions with external TID (RGHS/TPA) set.")
    public List<Admission> tids() {
        return service.tidList();
    }

    @GetMapping("/deaths")
    @Operation(summary = "Death list (M03 death handling)",
            description = "Discharged admissions where is_expired=true, ordered by dischargeDate desc.")
    public List<Admission> deaths() {
        return service.deathList();
    }

    @PostMapping("/jobs/bed-auto-charges")
    @Operation(summary = "Run legacy IPD bed auto-charge job for a date (idempotent)")
    public List<BedAutoChargeLog> triggerBedAutoCharges(@RequestParam(required = false) String date) {
        if (bedAutoChargeJob == null) return List.of();
        LocalDate d = (date == null || date.isBlank()) ? LocalDate.now() : LocalDate.parse(date.trim().substring(0, 10));
        return bedAutoChargeJob.postDailyBedCharges(d);
    }

    @GetMapping("/jobs/bed-auto-charges")
    @Operation(summary = "List IPD bed auto-charge log for a date")
    public List<BedAutoChargeLog> bedAutoChargeHistory(@RequestParam(required = false) String date) {
        if (bedAutoChargeJob == null) return List.of();
        LocalDate d = (date == null || date.isBlank()) ? LocalDate.now() : LocalDate.parse(date.trim().substring(0, 10));
        return bedAutoChargeJob.historyForDate(d);
    }
}
