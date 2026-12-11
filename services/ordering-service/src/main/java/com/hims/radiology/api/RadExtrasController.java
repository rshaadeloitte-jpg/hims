package com.hims.radiology.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.radiology.application.RadOrderService;
import com.hims.radiology.application.RadTemplateService;
import com.hims.radiology.domain.model.RadOrderDetail;
import com.hims.radiology.domain.model.RadStudyMaster;
import com.hims.radiology.domain.model.RadTemplate;
import com.hims.radiology.domain.repository.RadStudyMasterRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/radiology")
public class RadExtrasController {
    private final RadOrderService orderService;
    private final RadTemplateService templateService;
    private final RadStudyMasterRepository studyRepo;

    @Autowired
    public RadExtrasController(RadOrderService orderService,
                               RadTemplateService templateService,
                               @Autowired(required = false) RadStudyMasterRepository studyRepo) {
        this.orderService = orderService;
        this.templateService = templateService;
        this.studyRepo = studyRepo;
    }

    public RadExtrasController(RadOrderService orderService, RadTemplateService templateService) {
        this(orderService, templateService, null);
    }

    @GetMapping("/studies")
    public List<RadStudyMaster> listStudies(@RequestParam(required = false) String modality) {
        if (studyRepo == null) return List.of();
        String mod = (modality == null || modality.isBlank()) ? null : modality.trim();
        return studyRepo.findByStatusTrueOrderByItemNameAsc().stream()
                .filter(s -> mod == null || mod.equalsIgnoreCase(s.getModality()))
                .toList();
    }

    @PostMapping("/studies")
    public ResponseEntity<RadStudyMaster> createStudy(@RequestBody RadStudyMaster body) {
        body.setItemId(studyRepo.nextId());
        body.setStatus(true);
        return ResponseEntity.status(HttpStatus.CREATED).body(studyRepo.save(body));
    }

    @PostMapping("/orders/{orderId}/lines/{lineNo}/retest")
    public RadOrderDetail requestRetest(@PathVariable long orderId, @PathVariable long lineNo, @RequestBody(required = false) JsonNode body) {
        return orderService.requestRetest(orderId, lineNo, body == null ? null : body.path("reason").asText());
    }

    @PostMapping("/orders/{orderId}/lines/{lineNo}/reschedule")
public RadOrderDetail reschedule(@PathVariable long orderId, @PathVariable long lineNo, @RequestBody JsonNode body) {
        return orderService.reschedule(orderId, lineNo, java.sql.Timestamp.valueOf(body.path("rescheduledTo").asText().replace("T", " ").replace("Z", "")));
    }

    @PostMapping("/templates")
    public ResponseEntity<RadTemplate> createTemplate(@RequestBody JsonNode body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(templateService.create(
                body.path("code").asText(),
                body.path("modality").asText(),
                body.path("body").asText(),
                body.path("description").isMissingNode() || body.path("description").isNull() ? null : body.path("description").asText()));
    }
    @GetMapping("/templates")
    public List<RadTemplate> listTemplates(@RequestParam(required = false) String modality) {
        return templateService.list(modality);
    }
    @GetMapping("/templates/{id}")
    public RadTemplate getTemplate(@PathVariable long id) { return templateService.get(id); }

    @GetMapping("/orders/{orderId}/pacs-viewer")
    public java.util.Map<String, Object> pacsViewer(@PathVariable long orderId) {
        String acc = "ACC-RAD-" + String.format("%06d", orderId);
        String studyUid = "1.2.826.0.1.3680043.8.498." + (100000 + (orderId % 899999));
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("sandbox", true);
        out.put("orderId", orderId);
        out.put("accessionNo", acc);
        out.put("studyInstanceUid", studyUid);
        out.put("aeTitle", "IHMS_PACS_SBX");
        out.put("viewerUrl", "/api/v1/sandbox/pacs/studies/" + acc + "/viewer");
        out.put("wadoRsUrl", "http://orthanc-sandbox.ihms.local:8042/dicom-web/studies/" + studyUid);
        out.put("seriesCount", 2);
        out.put("instanceCount", 36);
        out.put("status", "AVAILABLE");
        return out;
    }

    @GetMapping("/pacs/worklist")
    public java.util.Map<String, Object> pacsWorklist(@RequestParam(required = false) String modality) {
        java.util.List<java.util.Map<String, Object>> studies = studyRepo == null ? java.util.List.of()
                : studyRepo.findByStatusTrueOrderByItemNameAsc().stream()
                    .filter(s -> modality == null || modality.isBlank() || modality.equalsIgnoreCase(s.getModality()))
                    .map(s -> java.util.Map.<String, Object>of(
                            "studyCode", s.getItemCode(),
                            "studyName", s.getItemName(),
                            "modality", s.getModality() == null ? "CR" : s.getModality(),
                            "aeTitle", "IHMS_" + (s.getModality() == null ? "CR" : s.getModality()) + "_SBX",
                            "status", "READY"
                    )).toList();
        return java.util.Map.of("sandbox", true, "aeTitle", "IHMS_PACS_SBX", "count", studies.size(), "items", studies);
    }
}
