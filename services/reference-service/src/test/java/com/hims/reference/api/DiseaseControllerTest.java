package com.hims.reference.api;

import com.hims.reference.application.DiseaseService;
import com.hims.reference.application.DiseaseService.Disease;
import com.hims.reference.configuration.JwtConfig;
import com.hims.reference.configuration.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DiseaseController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class DiseaseControllerTest {

    private static final String MAPPING = "/api/v1/masters/diseases/ICD10/E11.9/complaints/5";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DiseaseService service;

    @Test
    void anyStaffCanSearch() throws Exception {
        when(service.search("E11", "ICD10", null))
                .thenReturn(List.of(new Disease("ICD10", "E11.9", "Type 2 diabetes mellitus", true, "FY2027")));
        mockMvc.perform(get("/api/v1/masters/diseases/search?q=E11&system=ICD10").with(user("n").roles("NURSE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("E11.9"))
                .andExpect(jsonPath("$[0].codingSystem").value("ICD10"));
    }

    @Test
    void doctorCanMap_codeKeepsItsDot_andTheirNameIsRecorded() throws Exception {
        mockMvc.perform(put(MAPPING).with(user("drrao").roles("DOCTOR"))).andExpect(status().isNoContent());
        verify(service).map("ICD10", "E11.9", 5L, "drrao");
    }

    @Test
    void otherStaffCannotChangeMappings() throws Exception {
        mockMvc.perform(put(MAPPING).with(user("n").roles("NURSE"))).andExpect(status().isForbidden());
        mockMvc.perform(delete(MAPPING).with(user("n").roles("NURSE"))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
}
