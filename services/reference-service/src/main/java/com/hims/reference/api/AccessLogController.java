package com.hims.reference.api;

import com.hims.reference.application.AccessLogService;
import com.hims.reference.application.AccessLogService.AccessEntry;
import com.hims.reference.application.exceptions.InvalidMasterRequestException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Who opened what. Admin only (SecurityConfig, /commons/audit/**); a hospital admin sees their own hospital. */
@RestController
public class AccessLogController {

    private final AccessLogService service;

    public AccessLogController(AccessLogService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/commons/audit/access")
    public List<AccessEntry> access(@RequestParam(required = false) String username,
                                    @RequestParam(required = false) Long patientId,
                                    @AuthenticationPrincipal Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        boolean superAdmin = roles != null && roles.stream().anyMatch("superadmin"::equalsIgnoreCase);
        Long unitId = jwt.getClaim("unit") instanceof Number n ? n.longValue() : null;
        if (!superAdmin && unitId == null) {
            throw new InvalidMasterRequestException("BEXA003", "Your account has no hospital");
        }
        return service.find(username, patientId, superAdmin ? null : unitId);
    }
}
