package com.hims.lab.api;

import com.hims.lab.application.exceptions.InvalidLabRequestException;
import com.hims.lab.application.exceptions.LabEntityNotFoundException;
import com.hims.lab.domain.model.LabTestMaster;
import com.hims.lab.domain.repository.LabTestMasterRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * M15 Lab Test Master Catalog API (/api/v1/lab/tests).
 */
@RestController
@RequestMapping("/api/v1/lab/tests")
public class LabTestMasterController {

    private final LabTestMasterRepository repo;

    public LabTestMasterController(LabTestMasterRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<LabTestMaster> list(
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean isOutsourced,
            @RequestParam(required = false) String search) {
        String deptNorm = (department == null || department.isBlank()) ? null : department.trim();
        String searchNorm = (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);
        return repo.findByStatusTrueOrderByTestNameAsc().stream()
                .filter(t -> deptNorm == null || deptNorm.equalsIgnoreCase(t.getDepartment()))
                .filter(t -> isOutsourced == null || isOutsourced.equals(t.getIsOutsourced()))
                .filter(t -> searchNorm == null
                        || (t.getTestName() != null && t.getTestName().toLowerCase(Locale.ROOT).contains(searchNorm))
                        || (t.getTestCode() != null && t.getTestCode().toLowerCase(Locale.ROOT).contains(searchNorm)))
                .toList();
    }

    @GetMapping("/{id}")
    public LabTestMaster get(@PathVariable long id) {
        return repo.findById(id)
                .orElseThrow(() -> new LabEntityNotFoundException("NOT_FOUND", "Lab test not found: " + id));
    }

    @PostMapping
    public ResponseEntity<LabTestMaster> create(@RequestBody LabTestMaster body) {
        if (body == null || body.getTestCode() == null || body.getTestCode().isBlank()
                || body.getTestName() == null || body.getTestName().isBlank()) {
            throw new InvalidLabRequestException("LAB_REQ_INVALID", "testCode and testName are required");
        }
        body.setTestId(repo.nextId());
        if (body.getDepartment() == null || body.getDepartment().isBlank()) body.setDepartment("PATHOLOGY");
        if (body.getSampleType() == null || body.getSampleType().isBlank()) body.setSampleType("Serum");
        if (body.getContainerType() == null || body.getContainerType().isBlank()) body.setContainerType("Plain Tube");
        body.setStatus(true);
        body.setAddedDatetime(Timestamp.from(Instant.now()));
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(body));
    }
}
