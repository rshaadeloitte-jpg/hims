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
@RequestMapping({"/api/reports/statistical", "/api/v1/reports/statistical"})
public class StatisticalReportsController {

    private final SpecializedReportsService service;

    public StatisticalReportsController(SpecializedReportsService service) {
        this.service = service;
    }

    @GetMapping("/disease-prevalence")
    public Map<String, Object> d(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("disease_prevalence", "Disease Prevalence", dateFrom, dateTo);
    }

    @GetMapping("/readmission-rate")
    public Map<String, Object> r(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("readmission_rate", "Readmission Rate", dateFrom, dateTo);
    }

    @GetMapping("/mortality-rate")
    public Map<String, Object> m(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("mortality_rate", "Mortality Rate", dateFrom, dateTo);
    }

    @GetMapping("/avg-length-of-stay")
    public Map<String, Object> a(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("avg_length_of_stay", "Average Length of Stay", dateFrom, dateTo);
    }

    @GetMapping("/satisfaction")
    public Map<String, Object> s(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("patient_satisfaction", "Patient Satisfaction", dateFrom, dateTo);
    }

    @GetMapping("/revenue-service-line")
    public Map<String, Object> rev(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("revenue_by_service_line", "Revenue by Service Line", dateFrom, dateTo);
    }

    @GetMapping("/cost-per-patient")
    public Map<String, Object> c(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("cost_per_patient", "Cost per Patient", dateFrom, dateTo);
    }

    @GetMapping("/resource-efficiency")
    public Map<String, Object> res(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("resource_utilization", "Resource Utilization", dateFrom, dateTo);
    }

    @GetMapping("/staff-productivity")
    public Map<String, Object> st(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("staff_productivity", "Staff Productivity", dateFrom, dateTo);
    }

    @GetMapping("/equipment-utilization")
    public Map<String, Object> eq(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("equipment_utilization", "Equipment Utilization", dateFrom, dateTo);
    }

    private Map<String, Object> run(String code, String title, String dateFrom, String dateTo) {
        LocalDate from = EventIngressService.parseDateStrict(dateFrom, "dateFrom");
        LocalDate to = EventIngressService.parseDateStrict(dateTo, "dateTo");
        return service.runReport("STATISTICAL", code, title, from, to);
    }
}
