package com.hims.reference.application;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

/** Reads the HIPAA access log (ihms_audit.access_log, created by iam V7). */
@Service
@Transactional(readOnly = true)
public class AccessLogService {

    public record AccessEntry(long id, OffsetDateTime occurredAt, String service, String username, Long unitId,
                              String method, String path, Long patientId, int status, String remoteIp) {}

    private final JdbcClient jdbc;

    public AccessLogService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Newest 200 first. A null unitId means every hospital (super admin only). */
    public List<AccessEntry> find(String username, Long patientId, Long unitId) {
        return jdbc.sql("""
                SELECT id, occurred_at, service, username, unit_id, method, path, patient_id, status, remote_ip
                FROM ihms_audit.access_log
                WHERE (CAST(:username AS varchar) IS NULL OR lower(username) = lower(:username))
                  AND (CAST(:patientId AS bigint) IS NULL OR patient_id = :patientId)
                  AND (CAST(:unitId AS bigint) IS NULL OR unit_id = :unitId)
                ORDER BY id DESC LIMIT 200
                """)
                .param("username", username == null || username.isBlank() ? null : username.trim())
                .param("patientId", patientId)
                .param("unitId", unitId)
                .query(AccessEntry.class).list();
    }
}
