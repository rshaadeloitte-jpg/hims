package com.hims.patient.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

class PhiAccessLogFilterTest {

    private final JdbcTemplate db = mock(JdbcTemplate.class);
    private final PhiAccessLogFilter filter = new PhiAccessLogFilter(provider(db));

    @Test
    void recordsPatientAndDeniedStatus_butNeverTheQueryString() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/v1/patients/42/visits");
        request.setQueryString("name=Secret");
        request.setParameter("name", "Secret");

        filter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> ((MockHttpServletResponse) res).setStatus(403));

        var calls = mockingDetails(db).getInvocations();
        assertThat(calls).hasSize(1);
        String args = Arrays.deepToString(calls.iterator().next().getArguments());
        assertThat(args).contains("/api/v1/patients/42/visits, 42, 403").doesNotContain("Secret");
    }

    @Test
    void auditDatabaseDown_doesNotStopTheRequest() {
        when(db.update(anyString(), any(Object[].class))).thenThrow(new DataAccessResourceFailureException("down"));

        assertThatCode(() -> filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/patients"),
                new MockHttpServletResponse(), (req, res) -> { })).doesNotThrowAnyException();
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<JdbcTemplate> provider(JdbcTemplate db) {
        ObjectProvider<JdbcTemplate> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(db);
        return p;
    }
}
