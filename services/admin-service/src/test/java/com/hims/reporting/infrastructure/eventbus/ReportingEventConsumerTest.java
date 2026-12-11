package com.hims.reporting.infrastructure.eventbus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.reporting.application.EventIngressService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ReportingEventConsumerTest {

    @Test
    @SuppressWarnings("unchecked")
    void handle_routesLabResultVerifiedAsLabVerifiedWithFallbackOpId() {
        EventIngressService ingress = mock(EventIngressService.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ReportingEventConsumer consumer = new ReportingEventConsumer(ingress, new ObjectMapper(), jdbc, 50, 5, 300);

        consumer.handle("""
                {"eventId":"evt-123","eventType":"LabResultVerified","payload":{"labOrderId":55}}
                """);

        ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
        verify(ingress).ingest(eq(EventIngressService.EV_LAB_VERIFIED), cap.capture());
        assertThat(cap.getValue().get("opId")).isEqualTo("evt-123");
    }

    @Test
    void handle_ignoresUnsupportedEventType() {
        EventIngressService ingress = mock(EventIngressService.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        ReportingEventConsumer consumer = new ReportingEventConsumer(ingress, new ObjectMapper(), jdbc, 50, 5, 300);

        consumer.handle("""
                {"eventId":"evt-9","eventType":"SomethingElse","payload":{"id":1}}
                """);
        verifyNoInteractions(ingress);
    }
}
