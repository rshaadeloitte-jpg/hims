package com.hims.reference.api;

import com.hims.reference.application.ConcessionTemplateService;
import com.hims.reference.application.MasterReadUseCase;
import com.hims.reference.application.TariffMasterService;
import com.hims.reference.configuration.JwtConfig;
import com.hims.reference.configuration.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TariffMasterController.class)
@Import({SecurityConfig.class, JwtConfig.class})
@AutoConfigureMockMvc
class TariffMasterControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private TariffMasterService service;
    @MockitoBean private ConcessionTemplateService concessionService;
    @MockitoBean private MasterReadUseCase masterReadUseCase;

    @Test
    void serviceCategories_ok() throws Exception {
        when(service.listServiceCategories()).thenReturn(TariffMasterService.SERVICE_CATEGORIES);
        mockMvc.perform(get("/api/v1/masters/service-category/all").with(user("tester")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("CONSULTATION"));
    }

    @Test
    void postTariffs_withFilterBody_returnsSearchList() throws Exception {
        when(service.searchTariffs(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(List.of(Map.of("id", 1L, "serviceName", "Consultation")));
        mockMvc.perform(post("/api/v1/masters/tariffs")
                        .with(user("tester"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceCategory\":\"CONSULTATION\",\"page\":0,\"size\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].serviceName").value("Consultation"));
    }

    @Test
    void postTariffs_withCreateBody_returns201() throws Exception {
        when(service.createTariff(any())).thenReturn(Map.of("id", 5L, "serviceName", "CBC"));
        mockMvc.perform(post("/api/v1/masters/tariffs")
                        .with(user("tester"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\":10,\"serviceName\":\"CBC\",\"serviceCategory\":\"LABORATORY\",\"baseRate\":250}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void packagesAndHealthPlans_ok() throws Exception {
        when(service.listPackages(null)).thenReturn(List.of(Map.of("id", 1L, "packageCode", "PKG1")));
        when(service.listHealthPlans(null, null)).thenReturn(List.of(Map.of("id", 2L, "planCode", "RGHS")));

        mockMvc.perform(get("/api/v1/masters/packages/all").with(user("tester")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].packageCode").value("PKG1"));

        mockMvc.perform(get("/api/v1/masters/health-plans/all").with(user("tester")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].planCode").value("RGHS"));
    }
}
