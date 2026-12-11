package com.hims.ordering.api;

import com.hims.ordering.application.ClinicalWorkflowService;
import com.hims.ordering.configuration.JwtConfig;
import com.hims.ordering.configuration.SecurityConfig;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClinicalWorkflowController.class)
@Import({SecurityConfig.class, JwtConfig.class})
@AutoConfigureMockMvc
class ClinicalWorkflowControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private ClinicalWorkflowService service;

    @Test
    void orderSetsAndCwf_ok() throws Exception {
        when(service.listOrderSets()).thenReturn(List.of(Map.of("id", 1L, "code", "OS-1")));
        when(service.listCwf()).thenReturn(List.of(Map.of("cwfId", 2L, "cwfName", "Lab Approval")));
        when(service.listScwf()).thenReturn(List.of(Map.of("scwfId", 3L, "scwfName", "Stat Approval")));

        mockMvc.perform(get("/api/v1/order-sets").with(user("doc")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("OS-1"));
        mockMvc.perform(get("/api/v1/cwf").with(user("doc")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cwfName").value("Lab Approval"));
        mockMvc.perform(get("/api/v1/scwf").with(user("doc")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].scwfName").value("Stat Approval"));
    }

    @Test
    void advanceWorkflowStep_ok() throws Exception {
        when(service.advanceWorkflowStep(eq(10L), eq(1L), eq("complete"), any(), any()))
                .thenReturn(List.of(Map.of("stepId", 1L, "status", "COMPLETED")));
        mockMvc.perform(post("/api/v1/orders/10/workflow/1/complete")
                        .with(user("doc")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"ok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }
}
