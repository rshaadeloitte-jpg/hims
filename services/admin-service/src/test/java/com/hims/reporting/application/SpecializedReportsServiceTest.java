package com.hims.reporting.application;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SpecializedReportsServiceTest {

    @Test
    void runReport_computesSummaryFromRows() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(anyString(), any(Date.class), any(Date.class))).thenReturn(List.of(
                Map.of("stat_date", "2026-12-01", "head_code", "OPD", "total_amount", new BigDecimal("1500.00")),
                Map.of("stat_date", "2026-12-02", "head_code", "IPD", "total_amount", new BigDecimal("3500.00"))
        ));

        SpecializedReportsService svc = new SpecializedReportsService(jdbc);
        Map<String, Object> out = svc.runReport("OPERATIONAL", "billing_collection", "Billing Collection",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10));

        assertThat(out.get("reportCode")).isEqualTo("billing_collection");
        assertThat(out.get("rowCount")).isEqualTo(2);
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) out.get("summary");
        assertThat(summary.get("totalAmount")).isEqualTo(new BigDecimal("5000.00"));
    }

    @Test
    void dashboardTrend_revenueReturnsSeries() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(anyString(), any(Date.class), any(Date.class))).thenReturn(List.of(
                Map.of("label", "2026-12-09", "value", new BigDecimal("2000.00"))
        ));

        SpecializedReportsService svc = new SpecializedReportsService(jdbc);
        List<Map<String, Object>> series = svc.dashboardTrend("revenue", "7d");
        assertThat(series).hasSize(1);
        assertThat(series.get(0).get("label")).isEqualTo("2026-12-09");
        assertThat(SpecializedReportsService.parseWindowDays("7d")).isEqualTo(7);
        assertThat(SpecializedReportsService.parseWindowDays("90d")).isEqualTo(90);
    }
}
