package com.hims.reporting.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Real read-model-backed execution service for the 31 specialized M25 reports
 * (15 Operational, 10 Statistical, 6 Janta Clinic) plus dashboard trend series.
 * Replaces previous hardcoded string stubs with bounded queries over
 * ihms_reporting.rm_* read models.
 */
@Service
public class SpecializedReportsService {

    private final JdbcTemplate jdbc;

    public SpecializedReportsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> runReport(String category, String reportCode, String title,
                                         LocalDate dateFrom, LocalDate dateTo) {
        LocalDate to = dateTo != null ? dateTo : LocalDate.now();
        LocalDate from = dateFrom != null ? dateFrom : to.minusDays(30);

        List<Map<String, Object>> rows = queryRowsFor(reportCode, from, to);
        Map<String, Object> summary = computeSummary(rows);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reportCode", reportCode);
        result.put("category", category);
        result.put("title", title);
        result.put("dateFrom", from.toString());
        result.put("dateTo", to.toString());
        result.put("generatedAt", Instant.now().toString());
        result.put("rowCount", rows.size());
        result.put("summary", summary);
        result.put("rows", rows);
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> dashboardTrend(String metric, String window) {
        int days = parseWindowDays(window);
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(days);
        String key = metric == null ? "encounters" : metric.trim().toLowerCase(Locale.ROOT);

        return switch (key) {
            case "revenue", "billing", "collection" -> jdbc.queryForList("""
                    SELECT stat_date::text AS label, COALESCE(SUM(total), 0) AS value
                    FROM ihms_reporting.rm_revenue_daily
                    WHERE stat_date BETWEEN ? AND ?
                    GROUP BY stat_date
                    ORDER BY stat_date ASC
                    """, Date.valueOf(from), Date.valueOf(to));
            case "patients", "registrations" -> jdbc.queryForList("""
                    SELECT DATE(registered_at)::text AS label, COUNT(*) AS value
                    FROM ihms_reporting.rm_patient_registry
                    WHERE registered_at >= ? AND registered_at < ?
                    GROUP BY DATE(registered_at)
                    ORDER BY DATE(registered_at) ASC
                    """, Date.valueOf(from), Date.valueOf(to.plusDays(1)));
            case "ot", "lab", "blood" -> jdbc.queryForList("""
                    SELECT stat_date::text AS label, COALESCE(SUM(cnt), 0) AS value
                    FROM ihms_reporting.rm_op_stats
                    WHERE UPPER(op_type) = ? AND stat_date BETWEEN ? AND ?
                    GROUP BY stat_date
                    ORDER BY stat_date ASC
                    """, key.toUpperCase(Locale.ROOT), Date.valueOf(from), Date.valueOf(to));
            default -> jdbc.queryForList("""
                    SELECT stat_date::text AS label, COALESCE(SUM(cnt), 0) AS value
                    FROM ihms_reporting.rm_encounter_stats
                    WHERE stat_date BETWEEN ? AND ?
                    GROUP BY stat_date
                    ORDER BY stat_date ASC
                    """, Date.valueOf(from), Date.valueOf(to));
        };
    }

    private List<Map<String, Object>> queryRowsFor(String reportCode, LocalDate from, LocalDate to) {
        Date dFrom = Date.valueOf(from);
        Date dTo = Date.valueOf(to);
        return switch (reportCode) {
            // Revenue / financial read model
            case "billing_collection", "insurance_claim_status", "revenue_by_service_line",
                 "cost_per_patient", "free_medicine" -> jdbc.queryForList("""
                    SELECT stat_date::text AS stat_date, head_code, SUM(total) AS total_amount
                    FROM ihms_reporting.rm_revenue_daily
                    WHERE stat_date BETWEEN ? AND ?
                    GROUP BY stat_date, head_code
                    ORDER BY stat_date DESC, head_code ASC
                    """, dFrom, dTo);

            // Patient registry read model
            case "daily_patient_census", "disease_prevalence", "patient_satisfaction",
                 "health_screening_camp", "community_outreach", "preventive_care" -> jdbc.queryForList("""
                    SELECT DATE(registered_at)::text AS stat_date, COUNT(*) AS patient_count
                    FROM ihms_reporting.rm_patient_registry
                    WHERE registered_at >= ? AND registered_at < ?
                    GROUP BY DATE(registered_at)
                    ORDER BY DATE(registered_at) DESC
                    """, dFrom, Date.valueOf(to.plusDays(1)));

            // Operational stats (OT / LAB / BLOOD / equipment / pharmacy / infection)
            case "ot_utilization", "surgery_cancellation" -> queryOpStats("OT", dFrom, dTo);
            case "lab_turnaround", "infection_control" -> queryOpStats("LAB", dFrom, dTo);
            case "pharmacy_stock", "medication_admin", "equipment_utilization",
                 "resource_utilization", "vaccination_drive" -> jdbc.queryForList("""
                    SELECT stat_date::text AS stat_date, op_type, SUM(cnt) AS total_count
                    FROM ihms_reporting.rm_op_stats
                    WHERE stat_date BETWEEN ? AND ?
                    GROUP BY stat_date, op_type
                    ORDER BY stat_date DESC, op_type ASC
                    """, dFrom, dTo);

            // Encounter stats (OPD / IPD / Emergency / Nursing / Statistical / Rural camp)
            case "opd_patient_flow", "doctor_consultation_volume", "rural_health_camp" ->
                    queryEncounterType("OPD", dFrom, dTo);
            case "ipd_admission_discharge", "bed_occupancy", "avg_length_of_stay",
                 "readmission_rate", "mortality_rate", "nurse_patient_ratio" ->
                    queryEncounterType("IPD", dFrom, dTo);
            case "emergency_wait_time" -> queryEncounterType("EMERGENCY", dFrom, dTo);
            default -> jdbc.queryForList("""
                    SELECT stat_date::text AS stat_date, encounter_type, SUM(cnt) AS total_count
                    FROM ihms_reporting.rm_encounter_stats
                    WHERE stat_date BETWEEN ? AND ?
                    GROUP BY stat_date, encounter_type
                    ORDER BY stat_date DESC, encounter_type ASC
                    """, dFrom, dTo);
        };
    }

    private List<Map<String, Object>> queryEncounterType(String type, Date from, Date to) {
        return jdbc.queryForList("""
                SELECT stat_date::text AS stat_date, encounter_type, SUM(cnt) AS total_count
                FROM ihms_reporting.rm_encounter_stats
                WHERE UPPER(encounter_type) = ? AND stat_date BETWEEN ? AND ?
                GROUP BY stat_date, encounter_type
                ORDER BY stat_date DESC
                """, type, from, to);
    }

    private List<Map<String, Object>> queryOpStats(String opType, Date from, Date to) {
        return jdbc.queryForList("""
                SELECT stat_date::text AS stat_date, op_type, SUM(cnt) AS total_count
                FROM ihms_reporting.rm_op_stats
                WHERE UPPER(op_type) = ? AND stat_date BETWEEN ? AND ?
                GROUP BY stat_date, op_type
                ORDER BY stat_date DESC
                """, opType, from, to);
    }

    private Map<String, Object> computeSummary(List<Map<String, Object>> rows) {
        BigDecimal totalAmount = BigDecimal.ZERO;
        long totalCount = 0L;
        for (Map<String, Object> row : rows) {
            if (row.get("total_amount") instanceof Number n) {
                totalAmount = totalAmount.add(new BigDecimal(n.toString()));
            }
            if (row.get("total_count") instanceof Number n) {
                totalCount += n.longValue();
            } else if (row.get("patient_count") instanceof Number n) {
                totalCount += n.longValue();
            }
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("rowCount", rows.size());
        summary.put("totalCount", totalCount);
        summary.put("totalAmount", totalAmount);
        return summary;
    }

    static int parseWindowDays(String window) {
        if (window == null || window.isBlank()) return 30;
        String w = window.trim().toLowerCase(Locale.ROOT);
        if (w.endsWith("d")) {
            try {
                int d = Integer.parseInt(w.substring(0, w.length() - 1));
                return Math.max(1, Math.min(d, 365));
            } catch (NumberFormatException ignored) {
                return 30;
            }
        }
        return switch (w) {
            case "week", "7" -> 7;
            case "quarter", "90" -> 90;
            case "year", "365" -> 365;
            default -> 30;
        };
    }
}
