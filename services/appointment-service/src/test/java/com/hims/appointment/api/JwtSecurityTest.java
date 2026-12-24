package com.hims.appointment.api;

import com.hims.appointment.api.DoctorScheduleController;
import com.hims.appointment.application.AppointmentService;
import com.hims.appointment.configuration.JwtConfig;
import com.hims.appointment.configuration.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DoctorScheduleController.class)
@Import({SecurityConfig.class, JwtConfig.class})
@AutoConfigureMockMvc
class JwtSecurityTest {

    private static final String SECRET = "test-only-secret-key-0123456789abcdef0123456789abcdef";
    private static final String OTHER_SECRET = "another-test-secret-key-0123456789abcdef0123456789abcdef";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AppointmentService appointmentService;


    private String token(String secret, String issuer, List<String> roles, Instant expiry) throws Exception {
        MACSigner signer = new MACSigner(secret.getBytes(StandardCharsets.UTF_8));
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("tester")
                .claim("roles", roles)
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(expiry))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(signer);
        return jwt.serialize();
    }

    @Test
    void validToken_returns200OnBusinessEndpoint() throws Exception {
        String t = token(SECRET, "iam-service", List.of("staff"), Instant.now().plusSeconds(300));
        mockMvc.perform(get("/api/v1/doctors/schedules")
                        .header("Authorization", "Bearer " + t))
                .andExpect(status().isOk());
    }

    @Test
    void expiredToken_returns401() throws Exception {
        String t = token(SECRET, "iam-service", List.of("staff"), Instant.now().minusSeconds(300));
        mockMvc.perform(get("/api/v1/doctors/schedules")
                        .header("Authorization", "Bearer " + t))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongSignature_returns401() throws Exception {
        String t = token(OTHER_SECRET, "iam-service", List.of("staff"), Instant.now().plusSeconds(300));
        mockMvc.perform(get("/api/v1/doctors/schedules")
                        .header("Authorization", "Bearer " + t))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/doctors/schedules"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void kioskLookupsOfPatientData_needALogin() throws Exception {
        for (String path : List.of("appointments", "queue", "queue/dashboard", "lab-results?patientId=1",
                "registration/token/KSK-1", "anything-new")) {
            mockMvc.perform(get("/api/v1/kiosk/" + path)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void kioskScreens_stayPublic() throws Exception {
        // 404: past security, and this slice has no kiosk controllers
        for (String path : List.of("departments", "doctors", "slots")) {
            mockMvc.perform(get("/api/v1/kiosk/" + path)).andExpect(status().isNotFound());
        }
        for (String path : List.of("registration", "self-register", "appointments", "queue/token", "lab-results")) {
            mockMvc.perform(post("/api/v1/kiosk/" + path)).andExpect(status().isNotFound());
        }
    }
}
