package com.hims.reference.api;

import com.hims.reference.application.DiseaseService;
import com.hims.reference.application.DiseaseService.Disease;
import com.hims.reference.application.DiseaseService.MappedComplaint;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/** Mapping writes are limited to admins and doctors in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/masters/diseases")
@Tag(name = "Disease master", description = "ICD-10-CM and ICD-11 diseases with their complaints")
public class DiseaseController {

    private final DiseaseService service;

    public DiseaseController(DiseaseService service) {
        this.service = service;
    }

    @GetMapping("/search")
    public List<Disease> search(@RequestParam(required = false) String q,
                                @RequestParam(required = false) String system,
                                @RequestParam(required = false) Integer limit) {
        return service.search(q, system, limit);
    }

    @GetMapping("/{system}/{code}/complaints")
    public List<MappedComplaint> complaints(@PathVariable String system, @PathVariable String code) {
        return service.complaints(system, code);
    }

    @PutMapping("/{system}/{code}/complaints/{complaintId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void map(@PathVariable String system, @PathVariable String code, @PathVariable long complaintId,
                    Principal principal) {
        service.map(system, code, complaintId, principal.getName());
    }

    @DeleteMapping("/{system}/{code}/complaints/{complaintId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unmap(@PathVariable String system, @PathVariable String code, @PathVariable long complaintId) {
        service.unmap(system, code, complaintId);
    }
}
