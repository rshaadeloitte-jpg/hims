package com.hims.reference.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.reference.application.ConcessionTemplateService;
import com.hims.reference.application.MasterReadUseCase;
import com.hims.reference.application.TariffMasterService;
import com.hims.reference.domain.model.ConcessionTemplate;
import com.hims.reference.domain.model.MasterEntityBase;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * M05 Tariff, Package, Health Plan & Copay REST API.
 * Exposes exact paths consumed by frontend features/tariffs and billing lookups.
 */
@RestController
public class TariffMasterController {

    private final TariffMasterService service;
    private final ConcessionTemplateService concessionService;
    private final MasterReadUseCase masterReadUseCase;

    public TariffMasterController(
            TariffMasterService service,
            ConcessionTemplateService concessionService,
            MasterReadUseCase masterReadUseCase) {
        this.service = service;
        this.concessionService = concessionService;
        this.masterReadUseCase = masterReadUseCase;
    }

    // ---- Service categories -------------------------------------------------

    @GetMapping("/api/v1/masters/service-category/all")
    public List<String> serviceCategories() {
        return service.listServiceCategories();
    }

    // ---- Tariffs ------------------------------------------------------------

    @GetMapping({"/api/v1/masters/tariffs", "/api/v1/masters/tariffs/all", "/api/v1/tariffs"})
    public List<Map<String, Object>> listTariffs(
            @RequestParam(required = false) String serviceCategory,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return service.searchTariffs(serviceCategory, search, status, page, size);
    }

    /**
     * Supports both creating a tariff (when serviceId & serviceName are supplied)
     * and filter-search POSTs from the tariffs UI (when filter-only body is supplied).
     */
    @PostMapping({"/api/v1/masters/tariffs", "/api/v1/tariffs"})
    public ResponseEntity<Object> createOrSearchTariff(@RequestBody(required = false) JsonNode body) {
        if (body != null && body.has("serviceId") && body.has("serviceName")) {
            return ResponseEntity.status(HttpStatus.CREATED).body(service.createTariff(body));
        }
        String category = body == null ? null : body.path("serviceCategory").asText(null);
        String search = body == null ? null : body.path("search").asText(null);
        String status = body == null ? null : body.path("status").asText(null);
        int page = body == null ? 0 : body.path("page").asInt(0);
        int size = body == null ? 50 : body.path("size").asInt(50);
        return ResponseEntity.ok(service.searchTariffs(category, search, status, page, size));
    }

    @GetMapping({"/api/v1/masters/tariffs/{id}", "/api/v1/tariffs/{id}"})
    public Map<String, Object> getTariff(@PathVariable long id) {
        return service.getTariff(id);
    }

    @PutMapping({"/api/v1/masters/tariffs/{id}", "/api/v1/tariffs/{id}"})
    public Map<String, Object> updateTariff(@PathVariable long id, @RequestBody JsonNode body) {
        return service.updateTariff(id, body);
    }

    @PostMapping("/api/v1/masters/tariffs/calculate-copay")
    public Map<String, Object> calculateCopay(@RequestBody JsonNode body) {
        long tariffId = body.path("tariffId").asLong(0L);
        Long planId = body.hasNonNull("healthPlanId") ? body.path("healthPlanId").asLong() : null;
        Integer age = body.hasNonNull("patientAge") ? body.path("patientAge").asInt() : null;
        Long genderId = body.hasNonNull("patientGenderId") ? body.path("patientGenderId").asLong() : null;
        BigDecimal qty = body.hasNonNull("qty") ? body.path("qty").decimalValue() : BigDecimal.ONE;
        return service.calculateCopay(tariffId, planId, age, genderId, qty);
    }

    // ---- Packages -----------------------------------------------------------

    @GetMapping({"/api/v1/masters/packages", "/api/v1/masters/packages/all", "/api/v1/packages"})
    public List<Map<String, Object>> listPackages(@RequestParam(required = false) String status) {
        return service.listPackages(status);
    }

    @GetMapping({"/api/v1/masters/packages/{id}", "/api/v1/packages/{id}"})
    public Map<String, Object> getPackage(@PathVariable long id) {
        return service.getPackage(id);
    }

    @PostMapping({"/api/v1/masters/packages", "/api/v1/packages"})
    public ResponseEntity<Map<String, Object>> createPackage(@RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createPackage(body));
    }

    @PutMapping({"/api/v1/masters/packages/{id}", "/api/v1/packages/{id}"})
    public Map<String, Object> updatePackage(@PathVariable long id, @RequestBody JsonNode body) {
        return service.updatePackage(id, body);
    }

    @GetMapping("/api/v1/masters/packages/{id}/class-rate/{classId}")
    public Map<String, Object> packageClassRate(@PathVariable long id, @PathVariable long classId) {
        return service.resolvePackageClassRate(id, classId);
    }

    // ---- Health Plans & Billing Sponsor/Concession Lookups ------------------

    @GetMapping({"/api/v1/masters/health-plans", "/api/v1/masters/health-plans/all", "/api/v1/health-plans"})
    public List<Map<String, Object>> listHealthPlans(
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) String status) {
        return service.listHealthPlans(companyId, status);
    }

    @GetMapping({"/api/v1/masters/health-plans/{id}", "/api/v1/health-plans/{id}"})
    public Map<String, Object> getHealthPlan(@PathVariable long id) {
        return service.getHealthPlan(id);
    }

    @PostMapping({"/api/v1/masters/health-plans", "/api/v1/health-plans"})
    public ResponseEntity<Map<String, Object>> createHealthPlan(@RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createHealthPlan(body));
    }

    @PutMapping({"/api/v1/masters/health-plans/{id}", "/api/v1/health-plans/{id}"})
    public Map<String, Object> updateHealthPlan(@PathVariable long id, @RequestBody JsonNode body) {
        return service.updateHealthPlan(id, body);
    }

    @GetMapping("/api/v1/sponsors")
    public List<? extends MasterEntityBase> listSponsors() {
        return masterReadUseCase.getAll("companymaster", Map.of(), null, null, 0, 0);
    }

    @GetMapping("/api/v1/sponsors/{companyId}/plans")
    public List<Map<String, Object>> listSponsorPlans(@PathVariable long companyId) {
        return service.listHealthPlans(companyId, "ACTIVE");
    }

    @GetMapping("/api/v1/concession-plans")
    public List<ConcessionTemplate> listConcessionPlans() {
        return concessionService.list(null, ConcessionTemplate.STATUS_ACTIVE);
    }
}
