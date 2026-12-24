package com.hims.iam.api;

import com.hims.iam.application.HospitalService;
import com.hims.iam.configuration.SecurityConfig;
import com.hims.iam.security.InMemoryTokenRevocationService;
import com.hims.iam.security.JwtAuthenticationFilter;
import com.hims.iam.security.JwtProperties;
import com.hims.iam.security.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnableConfigurationProperties(JwtProperties.class)
@WebMvcTest(HospitalController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class, InMemoryTokenRevocationService.class})
@AutoConfigureMockMvc
class HospitalControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean HospitalService hospitalService;

    @Test
    void register_isPublic() throws Exception {
        com.hims.iam.api.dto.HospitalDtos.HospitalView hv = new com.hims.iam.api.dto.HospitalDtos.HospitalView(1001L, "HOSP", "H", null, null, null, null, null, null, null, null, null, null, "ACTIVE", "PENDING", 0, null);
        when(hospitalService.register(any())).thenReturn(new com.hims.iam.api.dto.HospitalDtos.RegisterHospitalResponse(hv, 1L, "admin1", "tok", "Bearer", 1800));
        mockMvc.perform(post("/api/v1/hospitals/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hospitalName\":\"H\",\"contactNo\":\"123\",\"email\":\"a@b.in\",\"adminFullName\":\"A\",\"adminUsername\":\"admin1\",\"adminPassword\":\"StrongPass1\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void update_overLongField_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/hospitals/current").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"" + "x".repeat(101) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void current_requiresAuth() throws Exception {
        mockMvc.perform(get("/api/v1/hospitals/current"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void current_withAuth_ok() throws Exception {
        when(hospitalService.current(any())).thenReturn(new com.hims.iam.api.dto.HospitalDtos.HospitalView(1L, "DEFAULT", "Default", null, null, null, null, null, null, null, null, null, null, "ACTIVE", "COMPLETED", 0, null));
        mockMvc.perform(get("/api/v1/hospitals/current").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
