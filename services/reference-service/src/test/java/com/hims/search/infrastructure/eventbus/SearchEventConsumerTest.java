package com.hims.search.infrastructure.eventbus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.search.application.SearchIngestService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SearchEventConsumerTest {

    @Test
    @SuppressWarnings("unchecked")
    void handle_routesPatientRegisteredWithFallbackDocId() {
        SearchIngestService ingest = mock(SearchIngestService.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        SearchEventConsumer consumer = new SearchEventConsumer(ingest, new ObjectMapper(), jdbc, 50, 5, 300);

        consumer.handle("""
                {"eventId":"evt-1","eventType":"PatientRegistered","payload":{"patientId":42,"mrn":"26010100001"}}
                """);

        ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
        verify(ingest).ingest(eq(SearchIngestService.EV_PATIENT_REGISTERED), cap.capture());
        assertThat(cap.getValue().get("docId")).isEqualTo("42");
    }

    @Test
    void handle_skipsUnknownType() {
        SearchIngestService ingest = mock(SearchIngestService.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        SearchEventConsumer consumer = new SearchEventConsumer(ingest, new ObjectMapper(), jdbc, 50, 5, 300);

        consumer.handle("""
                {"eventId":"evt-2","eventType":"UnknownEvent","payload":{"id":1}}
                """);
        verifyNoInteractions(ingest);
    }
}
