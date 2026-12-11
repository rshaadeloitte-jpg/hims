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
@RequestMapping({"/api/reports/janta", "/api/v1/reports/janta"})
public class JantaClinicReportsController {

    private final SpecializedReportsService service;

    public JantaClinicReportsController(SpecializedReportsService service) {
        this.service = service;
    }

    @GetMapping("/rural-health-camp")
    public Map<String, Object> r(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("rural_health_camp", "Janta Clinic Rural Health Camp", dateFrom, dateTo);
    }

    @GetMapping("/free-medicine")
    public Map<String, Object> f(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("free_medicine", "Janta Clinic Free Medicine Distribution", dateFrom, dateTo);
    }

    @GetMapping("/vaccination-drive")
    public Map<String, Object> v(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("vaccination_drive", "Janta Clinic Vaccination Drive", dateFrom, dateTo);
    }

    @GetMapping("/health-screening")
    public Map<String, Object> h(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("health_screening_camp", "Janta Clinic Health Screening Camp", dateFrom, dateTo);
    }

    @GetMapping("/community-outreach")
    public Map<String, Object> c(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("community_outreach", "Janta Clinic Community Outreach", dateFrom, dateTo);
    }

    @GetMapping("/preventive-care")
    public Map<String, Object> p(@RequestParam(required = false) String dateFrom, @RequestParam(required = false) String dateTo) {
        return run("preventive_care", "Janta Clinic Preventive Care", dateFrom, dateTo);
    }

    private Map<String, Object> run(String code, String title, String dateFrom, String dateTo) {
        LocalDate from = EventIngressService.parseDateStrict(dateFrom, "dateFrom");
        LocalDate to = EventIngressService.parseDateStrict(dateTo, "dateTo");
        return service.runReport("JANTA_CLINIC", code, title, from, to);
    }
}
