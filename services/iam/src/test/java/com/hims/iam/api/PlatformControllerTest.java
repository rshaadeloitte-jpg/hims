package com.hims.iam.api;

import com.hims.iam.application.HospitalService;
import com.hims.iam.configuration.SecurityConfig;
import com.hims.iam.domain.repository.UserDetailRepository;
import com.hims.iam.domain.repository.UserRoleMasterRepository;
import com.hims.iam.domain.repository.UserRoleRepository;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@EnableConfigurationProperties(JwtProperties.class)
@WebMvcTest(PlatformController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenService.class, InMemoryTokenRevocationService.class})
@AutoConfigureMockMvc
class PlatformControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean HospitalService hospitalService;
    @MockitoBean UserDetailRepository userRepository;
    @MockitoBean UserRoleRepository userRoleRepository;
    @MockitoBean UserRoleMasterRepository roleMasterRepository;

    @Test
    void platform_requiresAuth() throws Exception {
        mockMvc.perform(get("/api/v1/platform/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void platform_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/platform/summary").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void platform_superadmin_ok() throws Exception {
        when(hospitalService.summary()).thenReturn(new com.hims.iam.api.dto.HospitalDtos.PlatformSummary(1,1,0,1,0,5,0));
        mockMvc.perform(get("/api/v1/platform/summary").with(user("superadmin").roles("SUPERADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void platform_hospitals_admin_forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/platform/hospitals").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void platform_hospitals_superadmin_ok() throws Exception {
        when(hospitalService.list(null,null)).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/platform/hospitals").with(user("superadmin").roles("SUPERADMIN")))
                .andExpect(status().isOk());
    }
}
