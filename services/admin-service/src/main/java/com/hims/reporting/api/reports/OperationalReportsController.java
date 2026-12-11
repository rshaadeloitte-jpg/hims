package com.hims.reporting.api.reports;

import com.hims.reporting.application.EventIngressService;
import com.hims.reporting.application.SpecializedReportsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping({"/api/reports/operational", "/api/v1/reports/operational"})
public class OperationalReportsController {

    private final SpecializedReportsService service;

    public OperationalReportsController(SpecializedReportsService service) {
        this.service = service;
    }

    @GetMapping("/daily-patient-census")
    public Map<String, Object> dailyCensus(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("daily_patient_census", "Daily Patient Census", dateFrom, dateTo);
    }

    @GetMapping("/opd-flow")
    public Map<String, Object> opdFlow(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("opd_patient_flow", "OPD Patient Flow", dateFrom, dateTo);
    }

    @GetMapping("/ipd-admission")
    public Map<String, Object> ipdAdm(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("ipd_admission_discharge", "IPD Admission & Discharge", dateFrom, dateTo);
    }

    @GetMapping("/ot-utilization")
    public Map<String, Object> otUtil(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("ot_utilization", "OT Utilization", dateFrom, dateTo);
    }

    @GetMapping("/emergency-wait")
    public Map<String, Object> emerg(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("emergency_wait_time", "Emergency Wait Time", dateFrom, dateTo);
    }

    @GetMapping("/pharmacy-stock")
    public Map<String, Object> pharm(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("pharmacy_stock", "Pharmacy Stock Movement", dateFrom, dateTo);
    }

    @GetMapping("/lab-turnaround")
    public Map<String, Object> lab(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("lab_turnaround", "Lab Turnaround", dateFrom, dateTo);
    }

    @GetMapping("/billing-collection")
    public Map<String, Object> bill(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("billing_collection", "Billing Collection", dateFrom, dateTo);
    }

    @GetMapping("/insurance-claims")
    public Map<String, Object> ins(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("insurance_claim_status", "Insurance Claim Status", dateFrom, dateTo);
    }

    @GetMapping("/consultation-volume")
    public Map<String, Object> doc(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("doctor_consultation_volume", "Doctor Consultation Volume", dateFrom, dateTo);
    }

    @GetMapping("/nurse-patient-ratio")
    public Map<String, Object> nurse(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("nurse_patient_ratio", "Nurse Patient Ratio", dateFrom, dateTo);
    }

    @GetMapping("/bed-occupancy")
    public Map<String, Object> bed(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("bed_occupancy", "Bed Occupancy", dateFrom, dateTo);
    }

    @GetMapping("/surgery-cancellation")
    public Map<String, Object> surg(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("surgery_cancellation", "Surgery Cancellation", dateFrom, dateTo);
    }

    @GetMapping("/medication-admin")
    public Map<String, Object> med(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("medication_admin", "Medication Administration", dateFrom, dateTo);
    }

    @GetMapping("/infection-control")
    public Map<String, Object> inf(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("infection_control", "Infection Control", dateFrom, dateTo);
    }

    private Map<String, Object> run(String code, String title, String dateFrom, String dateTo) {
        LocalDate from = EventIngressService.parseDateStrict(dateFrom, "dateFrom");
        LocalDate to = EventIngressService.parseDateStrict(dateTo, "dateTo");
        return service.runReport("OPERATIONAL", code, title, from, to);
    }
}
