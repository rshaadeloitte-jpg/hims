package com.hims.reporting.infrastructure.eventbus;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.reporting.application.EventIngressService;
import com.hims.reporting.application.exceptions.InvalidReportingRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PostgreSQL event-bus consumer feeding ihms_reporting rm_* read models
 * from Patient, Appointment, Billing, Payment, OT, and Lab outbox topics.
 */
@Component
@ConditionalOnProperty(name = "app.eventbus.consumer.enabled", havingValue = "true", matchIfMissing = true)
public class ReportingEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReportingEventConsumer.class);

    public static final String CONSUMER_GROUP = "reporting-readmodel";
    public static final List<String> TOPICS = List.of(
            "ihms.patient.registration",
            "ihms.appointment.encounter",
            "ihms.billing.events",
            "ihms.payment.events",
            "ihms.ot.events",
            "ihms.lab.events"
    );

    private static final Set<String> SUPPORTED_EVENTS = Set.of(
            EventIngressService.EV_PATIENT_REGISTERED,
            EventIngressService.EV_ENCOUNTER_CREATED,
            EventIngressService.EV_INVOICE_GENERATED,
            EventIngressService.EV_PAYMENT_RECEIVED,
            EventIngressService.EV_OT_COMPLETED,
            EventIngressService.EV_LAB_VERIFIED,
            "LabResultVerified",
            EventIngressService.EV_BLOOD_ISSUED
    );

    private static final String CLAIM_SQL = """
            UPDATE ihms_eventbus.delivery d
            SET status = 'PROCESSING', locked_at = NOW()
            FROM ihms_eventbus.event_log e
            WHERE e.id = d.event_log_id
              AND d.id IN (SELECT id FROM ihms_eventbus.delivery
                           WHERE consumer_group = ?
                             AND ((status = 'PENDING' AND next_attempt_at <= NOW())
                               OR (status = 'PROCESSING' AND locked_at < NOW() - make_interval(secs => ?)))
                           ORDER BY id
                           LIMIT ?
                           FOR UPDATE SKIP LOCKED)
            RETURNING d.id, d.retry_count, e.envelope::text AS envelope
            """;

    private final EventIngressService ingress;
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbc;
    private final int batchSize;
    private final int maxAttempts;
    private final int lockTimeoutSeconds;
    private volatile boolean subscribed;

    public ReportingEventConsumer(
            EventIngressService ingress,
            ObjectMapper mapper,
            JdbcTemplate jdbc,
            @Value("${app.eventbus.consumer.batch-size:50}") int batchSize,
            @Value("${app.eventbus.consumer.max-attempts:5}") int maxAttempts,
            @Value("${app.eventbus.consumer.lock-timeout-seconds:300}") int lockTimeoutSeconds) {
        this.ingress = ingress;
        this.mapper = mapper;
        this.jdbc = jdbc;
        this.batchSize = batchSize;
        this.maxAttempts = maxAttempts;
        this.lockTimeoutSeconds = lockTimeoutSeconds;
    }

    private record Claimed(long id, int retryCount, String envelope) {}

    @EventListener(ApplicationReadyEvent.class)
    public void subscribe() {
        try {
            for (String topic : TOPICS) {
                jdbc.update("""
                        INSERT INTO ihms_eventbus.subscription (consumer_group, topic) VALUES (?, ?)
                        ON CONFLICT (consumer_group, topic) DO NOTHING
                        """, CONSUMER_GROUP, topic);
            }
            subscribed = true;
        } catch (Exception e) {
            log.warn("Event-bus subscription {} not registered yet: {}", CONSUMER_GROUP, e.getMessage());
        }
    }

    @Scheduled(fixedDelayString = "${app.eventbus.consumer.poll-interval-ms:2000}")
    public void poll() {
        if (!subscribed) {
            subscribe();
            if (!subscribed) return;
        }
        List<Claimed> batch = jdbc.query(CLAIM_SQL,
                (rs, i) -> new Claimed(rs.getLong("id"), rs.getInt("retry_count"), rs.getString("envelope")),
                CONSUMER_GROUP, lockTimeoutSeconds, batchSize);
        batch.sort(Comparator.comparingLong(Claimed::id));
        for (Claimed c : batch) {
            try {
                handle(c.envelope());
                jdbc.update("UPDATE ihms_eventbus.delivery SET status = 'DONE', delivered_at = NOW(), locked_at = NULL WHERE id = ?",
                        c.id());
            } catch (EventIngressService.DuplicateIngestRaceException dup) {
                jdbc.update("UPDATE ihms_eventbus.delivery SET status = 'DONE', delivered_at = NOW(), locked_at = NULL WHERE id = ?",
                        c.id());
            } catch (InvalidReportingRequestException e) {
                log.error("Reporting event rejected (not retryable): delivery={}", c.id(), e);
                markFailed(c, e);
            } catch (Exception e) {
                int attempts = c.retryCount() + 1;
                if (attempts >= maxAttempts) {
                    markFailed(c, e);
                } else {
                    long delaySeconds = Math.min(300L, 2L << Math.min(attempts, 7));
                    jdbc.update("UPDATE ihms_eventbus.delivery SET status = 'PENDING', retry_count = ?, "
                                    + "next_attempt_at = NOW() + make_interval(secs => ?), locked_at = NULL, last_error = ? WHERE id = ?",
                            attempts, delaySeconds, String.valueOf(e), c.id());
                }
            }
        }
    }

    private void markFailed(Claimed c, Exception e) {
        jdbc.update("UPDATE ihms_eventbus.delivery SET status = 'FAILED', retry_count = ?, locked_at = NULL, last_error = ? WHERE id = ?",
                c.retryCount() + 1, String.valueOf(e), c.id());
    }

    @SuppressWarnings("unchecked")
    public void handle(String raw) {
        if (raw == null || raw.isBlank()) return;
        Map<String, Object> envelope;
        try {
            envelope = mapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Malformed reporting event envelope; skipping", e);
            return;
        }
        if (envelope == null) return;
        String eventType = envelope.get("eventType") == null ? null : String.valueOf(envelope.get("eventType"));
        if (eventType == null || !SUPPORTED_EVENTS.contains(eventType)) return;
        Object payloadObj = envelope.get("payload");
        if (!(payloadObj instanceof Map<?, ?>)) return;

        Map<String, Object> payload = new LinkedHashMap<>((Map<String, Object>) payloadObj);
        String normalizedType = "LabResultVerified".equals(eventType)
                ? EventIngressService.EV_LAB_VERIFIED
                : eventType;
        if ((EventIngressService.EV_OT_COMPLETED.equals(normalizedType)
                || EventIngressService.EV_LAB_VERIFIED.equals(normalizedType)
                || EventIngressService.EV_BLOOD_ISSUED.equals(normalizedType))
                && !payload.containsKey("opId") && envelope.get("eventId") != null) {
            payload.put("opId", String.valueOf(envelope.get("eventId")));
        }
        ingress.ingest(normalizedType, payload);
    }
}
