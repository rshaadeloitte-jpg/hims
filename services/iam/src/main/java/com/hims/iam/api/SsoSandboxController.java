package com.hims.iam.api;

import com.hims.iam.api.dto.AuthDtos.LoginResponse;
import com.hims.iam.application.AuthService;
import com.hims.iam.domain.model.UserDetail;
import com.hims.iam.domain.repository.UserDetailRepository;
import com.hims.iam.security.JwtTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dummy / Sandbox Keycloak, RajSSO, and ABDM HPR OIDC login provider.
 * Issues real signed HS256 JWT tokens in dev/sandbox mode without requiring an external IdP.
 * Anyone can become any user while it is on: off unless IHMS_SANDBOX_ENABLED=true, never with real patients.
 */
@RestController
@RequestMapping("/api/v1/auth/sso")
@Tag(name = "SSO Sandbox (Keycloak / RajSSO)", description = "Dummy OIDC/SSO login provider for dev/demo environments")
public class SsoSandboxController {

    private final boolean sandboxEnabled;
    private final UserDetailRepository userRepository;
    private final AuthService authService;
    private final JwtTokenService jwtTokenService;

    @Autowired
    public SsoSandboxController(
            @Value("${ihms.sandbox.enabled:false}") boolean sandboxEnabled,
            @Autowired(required = false) UserDetailRepository userRepository,
            @Autowired(required = false) AuthService authService,
            @Autowired(required = false) JwtTokenService jwtTokenService) {
        this.sandboxEnabled = sandboxEnabled;
        this.userRepository = userRepository;
        this.authService = authService;
        this.jwtTokenService = jwtTokenService;
    }

    @GetMapping("/providers")
    @Operation(summary = "List available dummy SSO providers (Keycloak, RajSSO, ABDM HPR)")
    public Map<String, Object> providers() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sandbox", sandboxEnabled);
        out.put("providers", List.of(
                Map.of("code", "KEYCLOAK_IHMS", "name", "Keycloak iHMS Realm (Sandbox)", "protocol", "OIDC", "status", "ACTIVE"),
                Map.of("code", "RAJSSO", "name", "Rajasthan Single Sign-On (RajSSO Sandbox)", "protocol", "SAML/OIDC", "status", "ACTIVE"),
                Map.of("code", "ABDM_HPR", "name", "ABDM Healthcare Professionals Registry SSO (Sandbox)", "protocol", "OIDC", "status", "ACTIVE")
        ));
        return out;
    }

    @PostMapping("/mock-login")
    @Operation(summary = "Simulate SSO callback and issue a real HS256 iHMS JWT")
    public ResponseEntity<?> mockLogin(@RequestBody(required = false) Map<String, String> body) {
        if (!sandboxEnabled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("errorCode", "SANDBOX_DISABLED", "message", "SSO sandbox login is disabled"));
        }
        String provider = body == null ? "KEYCLOAK_IHMS" : body.getOrDefault("provider", "KEYCLOAK_IHMS").toUpperCase(Locale.ROOT);
        String username = body == null ? "admin" : body.getOrDefault("username", "admin").trim();
        String role = body == null ? "ADMIN" : body.getOrDefault("role", "ADMIN").trim().toUpperCase(Locale.ROOT);

        if (userRepository != null && authService != null) {
            UserDetail existing = userRepository.findByUsernameIgnoreCase(username).orElse(null);
            if (existing != null && Boolean.TRUE.equals(existing.getStatus())) {
                LoginResponse session = authService.issueSession(existing, List.of(role));
                return ResponseEntity.ok(session);
            }
        }
        if (jwtTokenService == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("errorCode", "SSO_UNAVAILABLE", "message", "JWT service unavailable"));
        }
        String token = jwtTokenService.issue(username, 9001L, List.of(role), 1L,
                "Sandbox SSO User (" + provider + ")", "SMS Medical College & Hospital", "SMS-JAI", null);
        LoginResponse synthetic = new LoginResponse(token, "Bearer", jwtTokenService.ttlSeconds(),
                9001L, username, List.of(role),
                "Sandbox SSO User (" + provider + ")", 1L, "SMS Medical College & Hospital", "SMS-JAI", true);
        return ResponseEntity.ok(synthetic);
    }
}
