package com.hims.bloodbank.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.bloodbank.application.BagService;
import com.hims.bloodbank.application.BloodBankOperationsService;
import com.hims.bloodbank.application.exceptions.BloodBankEntityNotFoundException;
import com.hims.bloodbank.application.exceptions.InvalidBloodBankRequestException;
import com.hims.bloodbank.domain.model.BloodBag;
import com.hims.bloodbank.domain.model.BloodBankIndent;
import com.hims.bloodbank.domain.model.BloodCrossmatchResult;
import com.hims.bloodbank.domain.repository.BloodBagRepository;
import com.hims.bloodbank.domain.repository.BloodCrossmatchResultRepository;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * M17 Blood Bank stock summary, bag status update, cross-match query, and
 * indent status transition endpoints matching frontend bloodbank feature routes.
 */
@RestController
@RequestMapping("/api/v1")
public class BloodBankCompatController {

    private final BagService bagService;
    private final BloodBagRepository bagRepository;
    private final BloodCrossmatchResultRepository crossmatchRepository;
    private final BloodBankOperationsService opsService;

    public BloodBankCompatController(
            BagService bagService,
            BloodBagRepository bagRepository,
            BloodCrossmatchResultRepository crossmatchRepository,
            BloodBankOperationsService opsService) {
        this.bagService = bagService;
        this.bagRepository = bagRepository;
        this.crossmatchRepository = crossmatchRepository;
        this.opsService = opsService;
    }

    @GetMapping("/blood-bags/stock")
    public List<Map<String, Object>> stockSummary() {
        List<BloodBag> available = bagService.list(false);
        LocalDate soonCutoff = LocalDate.now().plusDays(7);
        Map<String, List<BloodBag>> byGroup = new LinkedHashMap<>();
        for (BloodBag b : available) {
            if (Boolean.TRUE.equals(b.getIsbagexpired())) continue;
            String bg = b.getBloodGroup() == null ? "UNKNOWN" : b.getBloodGroup().trim().toUpperCase(Locale.ROOT);
            byGroup.computeIfAbsent(bg, k -> new ArrayList<>()).add(b);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<String, List<BloodBag>> e : byGroup.entrySet()) {
            long expiringSoon = e.getValue().stream()
                    .filter(b -> b.getExpirydate() != null && !b.getExpirydate().isAfter(soonCutoff))
                    .count();
            int totalVolume = e.getValue().stream()
                    .mapToInt(b -> b.getVolumeMl() == null ? 0 : b.getVolumeMl())
                    .sum();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("bloodGroup", e.getKey());
            row.put("availableUnits", e.getValue().size());
            row.put("totalVolumeMl", totalVolume);
            row.put("expiringSoonUnits", expiringSoon);
            out.add(row);
        }
        return out;
    }

    @PatchMapping("/blood-bags/{id}/status")
    public BloodBag updateBagStatus(@PathVariable long id, @RequestBody JsonNode body) {
        BloodBag bag = bagService.get(id);
        String status = body == null ? "" : body.path("status").asText("").trim().toUpperCase(Locale.ROOT);
        switch (status) {
            case "ISSUED" -> bag.setIssued(true);
            case "EXPIRED", "DISCARDED" -> bag.setIsbagexpired(true);
            case "AVAILABLE" -> {
                bag.setIssued(false);
                bag.setIsbagexpired(false);
            }
            default -> throw new InvalidBloodBankRequestException("BLD_REQ_INVALID", "Unsupported bag status: " + status);
        }
        return bagRepository.save(bag);
    }

    @GetMapping("/blood/cross-matches")
    public List<BloodCrossmatchResult> listCrossMatches(@RequestParam(required = false) Long requisitionId) {
        return requisitionId != null
                ? crossmatchRepository.findByRequisitionId(requisitionId)
                : crossmatchRepository.findAll();
    }

    @GetMapping("/blood/cross-matches/{id}")
    public BloodCrossmatchResult getCrossMatch(@PathVariable long id) {
        return crossmatchRepository.findById(id)
                .orElseThrow(() -> new BloodBankEntityNotFoundException("NOT_FOUND", "Cross-match not found: " + id));
    }

    @PatchMapping("/blood/cross-matches/{id}/compatibility")
    public BloodCrossmatchResult updateCompatibility(@PathVariable long id, @RequestBody JsonNode body) {
        BloodCrossmatchResult cm = getCrossMatch(id);
        String result = body == null ? null : body.path("result").asText(body.path("compatibility").asText(null));
        if (result == null || result.isBlank()) {
            throw new InvalidBloodBankRequestException("BLD_REQ_INVALID", "result/compatibility is required");
        }
        cm.setResult(result.trim().toUpperCase(Locale.ROOT));
        return crossmatchRepository.save(cm);
    }

    @PatchMapping("/blood/indents/{id}/status")
    public BloodBankIndent updateIndentStatus(@PathVariable long id, @RequestBody JsonNode body) {
        String status = body == null ? "" : body.path("status").asText("").trim().toUpperCase(Locale.ROOT);
        return switch (status) {
            case "APPROVED", "2" -> opsService.approveIndent(id, null);
            case "ISSUED", "3" -> opsService.issueIndent(id);
            case "CANCELLED", "4" -> opsService.cancelIndent(id);
            default -> opsService.getIndent(id);
        };
    }

    @GetMapping("/blood/eraktkosh/availability")
    public Map<String, Object> eraktkoshAvailability(@RequestParam(required = false) String district) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sandbox", true);
        out.put("portal", "e-Raktkosh SANDBOX");
        out.put("district", district == null || district.isBlank() ? "Jaipur" : district.trim());
        out.put("localHospitalStock", stockSummary());
        out.put("networkCenters", List.of(
                Map.of("code", "RJ-JAI-001", "name", "SMS Hospital Blood Centre", "units", Map.of("O+", 34, "A+", 22, "B+", 28, "AB+", 12, "O-", 6)),
                Map.of("code", "RJ-JAI-002", "name", "Jaipuria Hospital Blood Bank", "units", Map.of("O+", 18, "A+", 14, "B+", 19, "AB+", 7, "O-", 3))
        ));
        out.put("syncedAt", java.time.Instant.now().toString());
        return out;
    }

    @PostMapping("/blood/eraktkosh/sync")
    public Map<String, Object> eraktkoshSync() {
        List<Map<String, Object>> local = stockSummary();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sandbox", true);
        out.put("syncId", "ERKT-SBX-" + System.currentTimeMillis());
        out.put("groupsPushed", local.size());
        out.put("status", "SYNCED");
        out.put("syncedAt", java.time.Instant.now().toString());
        return out;
    }
}
