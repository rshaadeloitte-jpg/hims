package com.hims.iam.api;

import com.hims.iam.api.dto.HospitalDtos.HospitalView;
import com.hims.iam.api.dto.HospitalDtos.OnboardingRequest;
import com.hims.iam.api.dto.HospitalDtos.RegisterHospitalRequest;
import com.hims.iam.api.dto.HospitalDtos.RegisterHospitalResponse;
import com.hims.iam.api.dto.HospitalDtos.UpdateHospitalRequest;
import com.hims.iam.application.HospitalService;
import com.hims.iam.security.AuthContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hospitals")
public class HospitalController {

    private final HospitalService hospitalService;

    public HospitalController(HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterHospitalResponse> register(@Valid @RequestBody RegisterHospitalRequest request) {
        RegisterHospitalResponse resp = hospitalService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @GetMapping("/current")
    public HospitalView current() {
        Long unitId = currentUnitId();
        return hospitalService.current(unitId);
    }

    @PutMapping("/current")
    public HospitalView update(@Valid @RequestBody UpdateHospitalRequest request) {
        Long unitId = currentUnitId();
        return hospitalService.update(unitId, request);
    }

    @PutMapping("/current/onboarding")
    public HospitalView onboarding(@RequestBody OnboardingRequest request) {
        Long unitId = currentUnitId();
        return hospitalService.onboarding(unitId, request.step(), request.completed());
    }

    private Long currentUnitId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getDetails() instanceof AuthContext ctx) {
            return ctx.unitId();
        }
        return null;
    }
}
