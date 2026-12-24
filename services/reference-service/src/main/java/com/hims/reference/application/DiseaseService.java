package com.hims.reference.application;

import com.hims.reference.application.exceptions.InvalidMasterRequestException;
import com.hims.reference.application.exceptions.MasterNotFoundException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Disease master (ICD-10-CM + ICD-11 view) and its complaint mapping. */
@Service
@Transactional
public class DiseaseService {

    public record Disease(String codingSystem, String code, String title, boolean selectable, String releaseVersion) {}

    /** {@code diseaseCode} is the code the mapping was made on: the disease itself or a parent it inherits from. */
    public record MappedComplaint(long complaintId, String code, String description, String diseaseCode, boolean reviewed) {}

    private final JdbcClient jdbc;

    public DiseaseService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Code prefix (dot optional) or words in the title. */
    // shortcut: scans ~134k rows per search, add a pg_trgm index if searches get slow
    @Transactional(readOnly = true)
    public List<Disease> search(String q, String system, Integer limit) {
        return jdbc.sql("""
                SELECT coding_system, code, title, selectable, release_version
                FROM ihms_master.disease_master
                WHERE status
                  AND (CAST(:system AS varchar) IS NULL OR coding_system = :system)
                  AND (starts_with(replace(code, '.', ''), replace(upper(:q), '.', ''))
                       OR position(lower(:q) IN lower(title)) > 0)
                ORDER BY (replace(code, '.', '') = replace(upper(:q), '.', '')) DESC,
                         starts_with(replace(code, '.', ''), replace(upper(:q), '.', '')) DESC,
                         starts_with(lower(title), lower(:q)) DESC, length(code), code
                LIMIT :limit
                """)
                .param("q", q == null ? "" : q.trim())
                .param("system", system == null || system.isBlank() ? null : system(system))
                .param("limit", Icd11Service.resolveLimit(limit))
                .query(Disease.class).list();
    }

    @Transactional(readOnly = true)
    public List<MappedComplaint> complaints(String system, String code) {
        String sys = system(system);
        requireDisease(sys, code);
        return jdbc.sql("""
                SELECT DISTINCT ON (c.description, c.id)
                       c.id AS complaint_id, c.code, c.description, m.disease_code, m.reviewed
                FROM ihms_master.disease_complaint_map m
                JOIN ihms_master.complaint_master c ON c.id = m.complaint_id AND c.status
                WHERE m.coding_system = :system AND starts_with(:code, m.disease_code)
                ORDER BY c.description, c.id, length(m.disease_code) DESC
                """)
                .param("system", sys).param("code", code)
                .query(MappedComplaint.class).list();
    }

    /** Adds the mapping, or confirms a starter one. */
    public void map(String system, String code, long complaintId, String username) {
        String sys = system(system);
        requireDisease(sys, code);
        if (jdbc.sql("SELECT count(*) FROM ihms_master.complaint_master WHERE id = :id AND status")
                .param("id", complaintId).query(Long.class).single() == 0) {
            throw new InvalidMasterRequestException("BEXA003", "Unknown complaint: " + complaintId);
        }
        jdbc.sql("""
                INSERT INTO ihms_master.disease_complaint_map (coding_system, disease_code, complaint_id, reviewed, updated_by)
                VALUES (:system, :code, :complaintId, TRUE, :username)
                ON CONFLICT (coding_system, disease_code, complaint_id) DO UPDATE
                SET reviewed = TRUE, updated_by = EXCLUDED.updated_by, updated_datetime = CURRENT_TIMESTAMP
                """)
                .param("system", sys).param("code", code).param("complaintId", complaintId).param("username", username)
                .update();
    }

    public void unmap(String system, String code, long complaintId) {
        int removed = jdbc.sql("""
                DELETE FROM ihms_master.disease_complaint_map
                WHERE coding_system = :system AND disease_code = :code AND complaint_id = :complaintId
                """)
                .param("system", system(system)).param("code", code).param("complaintId", complaintId)
                .update();
        if (removed == 0) {
            throw new MasterNotFoundException("NOT_FOUND", "Record not found");
        }
    }

    private void requireDisease(String system, String code) {
        if (jdbc.sql("SELECT count(*) FROM ihms_master.disease_master WHERE coding_system = :system AND code = :code")
                .param("system", system).param("code", code).query(Long.class).single() == 0) {
            throw new MasterNotFoundException("DISEASE_NOT_FOUND", system + " code not found: " + code);
        }
    }

    private static String system(String system) {
        String s = system.trim().toUpperCase(Locale.ROOT);
        if (!s.equals("ICD10") && !s.equals("ICD11")) {
            throw new InvalidMasterRequestException("BEXA003", "system must be ICD10 or ICD11");
        }
        return s;
    }
}
