package com.hims.iam.infrastructure.web;

import com.hims.iam.security.AuthContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HIPAA audit control (45 CFR 164.312(b)): one row in ihms_audit.access_log (iam V7) per API call.
 * Runs outside the security chain so that denied calls are recorded too. The query string is never
 * stored because searches carry names and phone numbers.
 */
// shortcut: patient_id comes from the URL only, record it from the body when a screen posts it there
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class PhiAccessLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(PhiAccessLogFilter.class);
    private static final Pattern PATIENT_PATH = Pattern.compile("/patients?/(\\d{1,18})(?:/|$)");

    /** Set by the login endpoints: the account being signed in to, also when the login fails. */
    public static final String LOGIN_USERNAME = "ihms.audit.loginUsername";


    private final RequestAttributeSecurityContextRepository contexts = new RequestAttributeSecurityContextRepository();
    private final ObjectProvider<JdbcTemplate> jdbc;

    public PhiAccessLogFilter(ObjectProvider<JdbcTemplate> jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean completed = false;
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            record(request, completed ? response.getStatus() : 500, response.getHeader("X-Request-ID"));
        }
    }

    private void record(HttpServletRequest request, int status, String correlationId) {
        JdbcTemplate db = jdbc.getIfAvailable();
        if (db == null) {
            return;   // web-layer tests have no database
        }
        try {
            Authentication auth = contexts.loadDeferredContext(request).get().getAuthentication();
            String username = auth == null ? null : auth.getName();
            Long userId = null;
            Long unitId = null;
            if (auth != null && auth.getDetails() instanceof AuthContext ctx) {
                userId = ctx.userId();
                unitId = ctx.unitId();
            } else if (request.getAttribute(LOGIN_USERNAME) instanceof String login) {
                username = login;
            }
            String ip = request.getHeader("X-Real-IP");
            db.update("""
                    INSERT INTO ihms_audit.access_log
                        (service, username, user_id, unit_id, method, path, patient_id, status, remote_ip, correlation_id)
                    VALUES ('iam', ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    cut(username, 100), userId, unitId, request.getMethod(), cut(request.getRequestURI(), 500),
                    patientId(request), status, cut(ip == null ? request.getRemoteAddr() : ip, 64), cut(correlationId, 128));
        } catch (RuntimeException e) {
            // Care must not stop because the audit table is unavailable; the gap is visible in the service log.
            log.error("ACCESS LOG WRITE FAILED method={} status={}", request.getMethod(), status, e);
        }
    }

    static Long patientId(HttpServletRequest request) {
        Matcher m = PATIENT_PATH.matcher(request.getRequestURI());
        if (m.find()) {
            return Long.valueOf(m.group(1));
        }
        String param = request.getParameter("patientId");
        return param != null && param.matches("\\d{1,18}") ? Long.valueOf(param) : null;
    }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
