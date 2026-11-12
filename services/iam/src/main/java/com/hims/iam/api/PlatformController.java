package com.hims.iam.api;

import com.hims.iam.api.dto.AuthDtos.LoginResponse;
import com.hims.iam.api.dto.HospitalDtos.PlatformHospitalRow;
import com.hims.iam.api.dto.HospitalDtos.PlatformSummary;
import com.hims.iam.api.dto.HospitalDtos.RegisterHospitalRequest;
import com.hims.iam.api.dto.HospitalDtos.StatusUpdateRequest;
import com.hims.iam.application.HospitalService;
import com.hims.iam.domain.model.UserDetail;
import com.hims.iam.domain.model.UserRole;
import com.hims.iam.domain.model.UserRoleMaster;
import com.hims.iam.domain.repository.UserDetailRepository;
import com.hims.iam.domain.repository.UserRoleMasterRepository;
import com.hims.iam.domain.repository.UserRoleRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/platform")
public class PlatformController {

    private final HospitalService hospitalService;
    private final UserDetailRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserRoleMasterRepository roleMasterRepository;

    public PlatformController(HospitalService hospitalService,
                              UserDetailRepository userRepository,
                              UserRoleRepository userRoleRepository,
                              UserRoleMasterRepository roleMasterRepository) {
        this.hospitalService = hospitalService;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleMasterRepository = roleMasterRepository;
    }

    @GetMapping("/summary")
    public PlatformSummary summary() {
        return hospitalService.summary();
    }

    @GetMapping("/hospitals")
    public List<PlatformHospitalRow> list(@RequestParam(required = false) String search,
                                          @RequestParam(required = false) String lifecycleStatus) {
        return hospitalService.list(search, lifecycleStatus);
    }

    @GetMapping("/hospitals/{id}")
    public PlatformHospitalRow get(@PathVariable Long id) {
        return hospitalService.getPlatformHospital(id);
    }

    @PostMapping("/hospitals")
    public ResponseEntity<PlatformHospitalRow> create(@Valid @RequestBody RegisterHospitalRequest request) {
        PlatformHospitalRow row = hospitalService.createPlatformHospital(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(row);
    }

    @PutMapping("/hospitals/{id}/status")
    public PlatformHospitalRow status(@PathVariable Long id, @RequestBody StatusUpdateRequest request) {
        return hospitalService.updateStatus(id, request.lifecycleStatus());
    }

    @PostMapping("/hospitals/{id}/access")
    public LoginResponse access(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? (String) auth.getPrincipal() : null;
        UserDetail superAdmin = userRepository.findByUsernameIgnoreCase(username).orElseThrow();
        List<String> roles = userRoleRepository.findByUserIdAndStatusTrue(superAdmin.getId()).stream()
                .map(g -> roleMasterRepository.findById(g.getRoleId()).map(UserRoleMaster::getCode).orElse(null))
                .filter(c -> c != null)
                .toList();
        return hospitalService.access(id, superAdmin.getUsername(), superAdmin.getId(), roles, superAdmin.getFullName());
    }
}
