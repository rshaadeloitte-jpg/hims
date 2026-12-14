package com.hims.queue.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.queue.application.exceptions.InvalidQueueRequestException;
import com.hims.queue.application.exceptions.QueueNotFoundException;
import com.hims.queue.domain.model.Counter;
import com.hims.queue.domain.model.DailyCounter;
import com.hims.queue.domain.model.QueueToken;
import com.hims.queue.domain.repository.CounterRepository;
import com.hims.queue.domain.repository.DailyCounterRepository;
import com.hims.queue.domain.repository.QueueTokenRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Queue & Kiosk token lifecycle (MIG-022 / S29) — clean target of the legacy
 * M27 cluster (QueueManagmentServiceImpl /queueManagment: manageTokenSchema,
 * callGetPatientListSchema, assignNextPatientToDoctor, stopAndStartCounterQueue).
 *
 * State machine (forward-only, documented improvement over legacy raw UPDATEs):
 *   WAITING(1) -> CALLED(2) -> COMPLETED(3) | NO_SHOW(4)
 *   transfer allowed from WAITING/CALLED -> back to WAITING at target counter.
 *
 * Priority: EMERGENCY(2) tokens jump ahead of NORMAL(1) on call-next (FIFO within
 * priority). Daily reset via daily_counter row per queue_date, bumped inside the
 * issuance transaction so rollback never burns a number (IMP-DEC-033 pattern;
 * legacy Redis <qName>_S counters leaked on rollback and were never source-of-truth).
 *
 * REST-only: no queue-produced events in KAFKA-EVENT-CATALOG phase 1.
 *
 * Appointment stitch (legacy PatientServiceHelper.save*PatientToDoctorQueue):
 *   check-in and walk-in create the encounter AND a WAITING token linked to
 *   appointment/encounter/doctor/cabin ({@link #ensureTokenForVisit}), so the
 *   patient is visible in the doctor's cabin queue without a manual token
 *   issue. Encounter completion/cancel/no-show closes the token.
 *
 * Deferred cross-domain integrations:
 *   - getLastVisitStatus split-brain read (UNKNOWN-026) — appointment/encounter domain
 *   - questionnaire attach (QuestionAnswerDto), patient photo, doctor batch slots
 *   - Redis/kiosk live display projection (optional; PG dashboard endpoint covers it)
 */
@Service
public class QueueService {

    private static final Logger log = LoggerFactory.getLogger(QueueService.class);

    public static final long AUDIT_ACTOR_ID = 1L;   // MIG-004: principal id

    private final QueueTokenRepository tokenRepository;
    private final CounterRepository counterRepository;
    private final DailyCounterRepository dailyCounterRepository;
    private final ObjectMapper objectMapper;

    @PersistenceContext
    private EntityManager em;

    public QueueService(QueueTokenRepository tokenRepository,
                        CounterRepository counterRepository,
                        DailyCounterRepository dailyCounterRepository,
                        ObjectMapper objectMapper) {
        this.tokenRepository = tokenRepository;
        this.counterRepository = counterRepository;
        this.dailyCounterRepository = dailyCounterRepository;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------ issue

    /**
     * Issue a token (legacy manageTokenSchema add). Server stamps queueDate,
     * daily tokenNo + display no. Starts WAITING; counter assigned at call-next
     * or explicit transfer.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QueueToken issue(JsonNode payload, Long unitId) {
        QueueToken t = bind(payload, QueueToken.class);
        if (t.getPatientId() == null || t.getDepartmentId() == null) {
            throw new InvalidQueueRequestException("BEXA003", "patientId and departmentId are required");
        }
        if (t.getPriority() != null && t.getPriority() != QueueToken.PRIORITY_NORMAL
                && t.getPriority() != QueueToken.PRIORITY_EMERGENCY) {
            throw new InvalidQueueRequestException("BEXA003", "Invalid priority: " + t.getPriority());
        }
        if (t.getQueueStatus() != null && t.getQueueStatus() != QueueToken.WAITING) {
            throw new InvalidQueueRequestException("BEXA003", "queueStatus is server-owned");
        }

        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        t.setId(nextId("queue_token_seq"));
        t.setQueueDate(today);
        t.setTokenNo(nextDailyNo(today));
        if (unitId != null) {
            t.setUnitId(unitId);
        }
        if (t.getStatus() == null) {
            t.setStatus(true);
        }
        t.setSynchronizedd(false);
        t.setAddedBy(AUDIT_ACTOR_ID);
        t.setAddedDatetime(Timestamp.from(Instant.now()));
        QueueToken saved = tokenRepository.save(t);
        log.info("Token issued id={} no={} patient={} dept={} emergency={}",
                saved.getId(), saved.getTokenNo(), saved.getPatientId(), saved.getDepartmentId(),
                saved.getPriority() == QueueToken.PRIORITY_EMERGENCY);
        return saved;
    }

    /**
     * Stitch an appointment visit into the doctor cabin queue (legacy
     * saveAppointmentPatientToDoctorQueue / savePatientToDoctorQueue).
     * Joins the caller's transaction (encounter creation) so a rollback never
     * leaves a token without a visit. Idempotent per encounter/appointment:
     * a repeat check-in returns the existing token.
     */
    @Transactional
    public QueueToken ensureTokenForVisit(Long patientId, Long doctorId, Long departmentId, Long unitId,
                                          String cabin, Long appointmentId, Long encounterId, short priority) {
        if (encounterId != null) {
            var existing = tokenRepository.findByEncounterId(encounterId);
            if (existing.isPresent()) return existing.get();
        }
        if (appointmentId != null) {
            var existing = tokenRepository.findByAppointmentId(appointmentId);
            if (existing.isPresent()) return existing.get();
        }
        if (patientId == null || departmentId == null) {
            throw new InvalidQueueRequestException("BEXA003",
                    "patientId and departmentId are required to queue a visit (legacy QUE007)");
        }
        QueueToken t = new QueueToken();
        t.setId(nextId("queue_token_seq"));
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        t.setQueueDate(today);
        t.setTokenNo(nextDailyNo(today));
        t.setPatientId(patientId);
        t.setDoctorId(doctorId);
        t.setDepartmentId(departmentId);
        t.setUnitId(unitId);
        t.setCabin(cabin);
        t.setAppointmentId(appointmentId);
        t.setEncounterId(encounterId);
        t.setPriority(priority);
        t.setQueueStatus(QueueToken.WAITING);
        t.setStatus(true);
        t.setSynchronizedd(false);
        t.setAddedBy(AUDIT_ACTOR_ID);
        t.setAddedDatetime(Timestamp.from(Instant.now()));
        QueueToken saved = tokenRepository.save(t);
        log.info("Visit queued: token {} patient={} doctor={} cabin={} appt={}",
                saved.getTokenNo(), patientId, doctorId, cabin, appointmentId);
        return saved;
    }

    /** Close the visit's token (consultation done / cancelled / no-show). No-op when none exists. */
    @Transactional
    public void closeTokenForEncounter(Long encounterId, short terminalStatus) {
        if (encounterId == null) return;
        tokenRepository.findByEncounterId(encounterId)
                .ifPresent(t -> closeToken(t, terminalStatus));
    }

    /** Close the appointment's token. No-op when the visit was never queued. */
    @Transactional
    public void closeTokenForAppointment(Long appointmentId, short terminalStatus) {
        if (appointmentId == null) return;
        tokenRepository.findByAppointmentId(appointmentId)
                .ifPresent(t -> closeToken(t, terminalStatus));
    }

    private void closeToken(QueueToken t, short terminalStatus) {
        if (!Boolean.TRUE.equals(t.getStatus()) || t.isTerminal()) return;
        t.setQueueStatus(terminalStatus);
        t.setCompletedAt(Timestamp.from(Instant.now()));
        t.setUpdatedBy(AUDIT_ACTOR_ID);
        tokenRepository.save(t);
    }

    /** Call the next waiting token for a doctor's cabin (legacy assignNextPatientToDoctor). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QueueToken callNextForDoctor(long doctorId) {
        List<QueueToken> next = tokenRepository.findNextByDoctor(
                LocalDate.now(ZoneId.systemDefault()), doctorId, QueueToken.WAITING, PageRequest.of(0, 1));
        if (next.isEmpty()) {
            throw new InvalidQueueRequestException("BEXA003", "Queue empty for doctor " + doctorId);
        }
        QueueToken t = next.getFirst();
        t.setQueueStatus(QueueToken.CALLED);
        Timestamp now = Timestamp.from(Instant.now());
        t.setCalledAt(now);
        t.setUpdatedBy(AUDIT_ACTOR_ID);
        t.setUpdatedDatetime(now);
        log.info("Token {} called for doctor {}", t.getTokenNo(), doctorId);
        return tokenRepository.save(t);
    }

    // -------------------------------------------------------------- call next

    /** Call the next waiting token for a counter's department (legacy assignNextPatientToDoctor). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QueueToken callNext(Long counterId) {
        Counter counter = counterRepository.findById(counterId)
                .orElseThrow(() -> new QueueNotFoundException("NOT_FOUND", "Counter not found: " + counterId));
        if (!Boolean.TRUE.equals(counter.getStatus())) {
            throw new InvalidQueueRequestException("BEXA003", "Counter is deactivated");
        }
        Long dept = counter.getDepartmentId();
        if (dept == null) {
            throw new InvalidQueueRequestException("BEXA003", "Counter has no department mapping");
        }
        Pageable one = PageRequest.of(0, 1);
        List<QueueToken> next = tokenRepository.findNext(LocalDate.now(ZoneId.systemDefault()), dept,
                QueueToken.WAITING, one);
        if (next.isEmpty()) {
            throw new InvalidQueueRequestException("BEXA003", "Queue empty for counter " + counter.getCode());
        }
        QueueToken t = next.getFirst();
        t.setCounterId(counter.getId());
        t.setQueueStatus(QueueToken.CALLED);
        t.setCalledAt(Timestamp.from(Instant.now()));
        t.setUpdatedBy(AUDIT_ACTOR_ID);
        log.info("Token {} called at counter {} ({})", t.getTokenNo(), counter.getCode(), counter.getId());
        return t;
    }

    // ---------------------------------------------------------------- actions

    @Transactional(readOnly = true)
    public List<QueueToken> listTokens(Long counterId) {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        return counterId == null
                ? tokenRepository.findByQueueDateAndStatusTrueOrderByIdAsc(today)
                : tokenRepository.findByQueueDateAndCounterIdAndStatusTrueOrderByIdAsc(today, counterId);
    }

    @Transactional(readOnly = true)
    public List<QueueToken> listTokensByDepartment(Long departmentId) {
        if (departmentId == null) throw new InvalidQueueRequestException("BEXA003", "departmentId is required");
        return tokenRepository.findByQueueDateAndDepartmentIdAndStatusTrueOrderByIdAsc(
                LocalDate.now(ZoneId.systemDefault()), departmentId);
    }

    @Transactional(readOnly = true)
    public List<Counter> listCountersByDepartment(Long departmentId) {
        if (departmentId == null) throw new InvalidQueueRequestException("BEXA003", "departmentId is required");
        return counterRepository.findByDepartmentIdAndStatusTrueOrderByIdAsc(departmentId);
    }

    /** Transfer a token to another counter (legacy stopAndStartCounterQueue parity). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QueueToken transfer(Long tokenId, JsonNode payload) {
        Long toCounterId = fieldAsLong(payload, "toCounterId");
        if (toCounterId == null) {
            throw new InvalidQueueRequestException("BEXA003", "toCounterId is required");
        }
        Counter target = counterRepository.findById(toCounterId)
                .orElseThrow(() -> new QueueNotFoundException("NOT_FOUND", "Counter not found: " + toCounterId));
        QueueToken t = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new QueueNotFoundException("NOT_FOUND", "Token not found"));
        if (!Boolean.TRUE.equals(t.getStatus())) {
            throw new InvalidQueueRequestException("BEXA003", "Invalid input data !");
        }
        if (t.isTerminal()) {
            throw new InvalidQueueRequestException("BEXA003",
                    "Cannot transfer a terminal token (status " + t.getQueueStatus() + ")");
        }
        t.setCounterId(target.getId());
        if (target.getDepartmentId() != null) {
            // token joins the target counter's department pool (stopAndStartCounterQueue
            // parity: moving a patient to another counter moves them into that queue)
            t.setDepartmentId(target.getDepartmentId());
        }
        // re-queue semantics: must be called again at the target counter
        t.setQueueStatus(QueueToken.WAITING);
        t.setCalledAt(null);
        t.setUpdatedBy(AUDIT_ACTOR_ID);
        log.info("Token {} transferred to counter {}", t.getTokenNo(), target.getCode());
        return t;
    }

    /** Mark a CALLED token as no-show (fetchAbsentToken parity). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QueueToken markNoShow(Long tokenId) {
        QueueToken t = requireTransition(tokenId, QueueToken.CALLED, "no-show");
        t.setQueueStatus(QueueToken.NO_SHOW);
        t.setCompletedAt(Timestamp.from(Instant.now()));
        t.setUpdatedBy(AUDIT_ACTOR_ID);
        log.info("Token {} marked NO_SHOW", t.getTokenNo());
        return t;
    }

    /** Complete a CALLED token (consultation done). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QueueToken complete(Long tokenId) {
        QueueToken t = requireTransition(tokenId, QueueToken.CALLED, "complete");
        t.setQueueStatus(QueueToken.COMPLETED);
        t.setCompletedAt(Timestamp.from(Instant.now()));
        t.setUpdatedBy(AUDIT_ACTOR_ID);
        log.info("Token {} completed", t.getTokenNo());
        return t;
    }

    // -------------------------------------------------------------- dashboard

    /** Display projection for kiosk/TV/nursing desk: counts + now-serving + waiting list. */
    @Transactional(readOnly = true)
    public Map<String, Object> dashboard(Long unitId) {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("queueDate", today.toString());
        out.put("waiting", tokenRepository.countByQueueDateAndQueueStatus(today, QueueToken.WAITING));
        out.put("called", tokenRepository.countByQueueDateAndQueueStatus(today, QueueToken.CALLED));
        out.put("completed", tokenRepository.countByQueueDateAndQueueStatus(today, QueueToken.COMPLETED));
        out.put("noShow", tokenRepository.countByQueueDateAndQueueStatus(today, QueueToken.NO_SHOW));

        List<QueueToken> calledNow = tokenRepository.findByDateAndStatus(today, QueueToken.CALLED, PageRequest.of(0, 200));
        Map<String, Object> nowServing = new LinkedHashMap<>();
        for (QueueToken t : calledNow) {
            if (t.getCounterId() != null) {
                nowServing.put(String.valueOf(t.getCounterId()), t.getTokenNo());   // last call wins per counter
            }
        }
        out.put("nowServing", nowServing);

        List<Map<String, Object>> waitingList = tokenRepository
                .findByDateAndStatus(today, QueueToken.WAITING, PageRequest.of(0, 20)).stream()
                .map(this::toSummary)
                .toList();
        out.put("waitingList", waitingList);
        return out;
    }

    /** Department-specific dashboard (M27 rad/patho): filtered by departmentId. */
    @Transactional(readOnly = true)
    public Map<String, Object> dashboardByDepartment(Long departmentId) {
        if (departmentId == null) throw new InvalidQueueRequestException("BEXA003", "departmentId is required");
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("queueDate", today.toString());
        out.put("departmentId", departmentId);
        out.put("waiting", tokenRepository.countByQueueDateAndDepartmentIdAndQueueStatus(today, departmentId, QueueToken.WAITING));
        out.put("called", tokenRepository.countByQueueDateAndDepartmentIdAndQueueStatus(today, departmentId, QueueToken.CALLED));
        out.put("completed", tokenRepository.countByQueueDateAndDepartmentIdAndQueueStatus(today, departmentId, QueueToken.COMPLETED));
        out.put("noShow", tokenRepository.countByQueueDateAndDepartmentIdAndQueueStatus(today, departmentId, QueueToken.NO_SHOW));

        List<QueueToken> calledNow = tokenRepository.findByDateDeptAndStatus(today, departmentId, QueueToken.CALLED, PageRequest.of(0, 200));
        Map<String, Object> nowServing = new LinkedHashMap<>();
        for (QueueToken t : calledNow) {
            if (t.getCounterId() != null) nowServing.put(String.valueOf(t.getCounterId()), t.getTokenNo());
        }
        out.put("nowServing", nowServing);
        List<Map<String, Object>> waitingList = tokenRepository
                .findByDateDeptAndStatus(today, departmentId, QueueToken.WAITING, PageRequest.of(0, 20)).stream()
                .map(this::toSummary).toList();
        out.put("waitingList", waitingList);
        // counters in this department (cabin board)
        out.put("counters", counterRepository.findByDepartmentIdAndStatusTrueOrderByIdAsc(departmentId).stream()
                .map(c -> Map.of("id", c.getId(), "code", c.getCode(), "name", c.getName())).toList());
        return out;
    }

    /** Cabin board: single counter's queue (M27 cabin queue board). */
    @Transactional(readOnly = true)
    public Map<String, Object> cabinBoard(Long counterId) {
        Counter c = counterRepository.findById(counterId)
                .orElseThrow(() -> new QueueNotFoundException("NOT_FOUND", "Counter not found: " + counterId));
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("counterId", c.getId());
        out.put("counterCode", c.getCode());
        out.put("departmentId", c.getDepartmentId());
        out.put("queueDate", today.toString());
        out.put("tokens", tokenRepository.findByQueueDateAndCounterIdAndStatusTrueOrderByIdAsc(today, counterId).stream()
                .map(this::toSummary).toList());
        // if counter has department, include dept waiting as well
        if (c.getDepartmentId() != null) {
            out.put("departmentWaiting", tokenRepository.countByQueueDateAndDepartmentIdAndQueueStatus(today, c.getDepartmentId(), QueueToken.WAITING));
        }
        return out;
    }

    /** Doctor batch queue (M27): tokens assigned to any active counter of this doctor or their department. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> doctorBatch(long doctorId, String dateRaw) {
        LocalDate date = (dateRaw == null || dateRaw.isBlank())
                ? LocalDate.now(ZoneId.systemDefault())
                : LocalDate.parse(dateRaw.trim().substring(0, 10));
        List<Counter> counters = counterRepository.findByDoctorIdAndStatusTrueOrderByIdAsc(doctorId);
        java.util.Set<Long> counterIds = new java.util.HashSet<>();
        java.util.Set<Long> deptIds = new java.util.HashSet<>();
        for (Counter c : counters) {
            counterIds.add(c.getId());
            if (c.getDepartmentId() != null) deptIds.add(c.getDepartmentId());
        }
        List<QueueToken> allToday = tokenRepository.findByQueueDateAndStatusTrueOrderByIdAsc(date);
        return allToday.stream()
                // Cabin-queue tokens carry doctor_id directly (check-in/walk-in stitch);
                // counter/department match keeps manually issued tokens visible too.
                .filter(t -> (t.getDoctorId() != null && t.getDoctorId() == doctorId)
                        || (t.getCounterId() != null && counterIds.contains(t.getCounterId()))
                        || (t.getDepartmentId() != null && deptIds.contains(t.getDepartmentId())))
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("tokenId", t.getId());
                    m.put("tokenNo", t.getTokenNo());
                    m.put("patientId", t.getPatientId());
                    m.put("doctorId", t.getDoctorId());
                    m.put("appointmentId", t.getAppointmentId());
                    m.put("encounterId", t.getEncounterId());
                    m.put("cabin", t.getCabin());
                    m.put("counterId", t.getCounterId());
                    m.put("departmentId", t.getDepartmentId());
                    m.put("priority", t.getPriority() != null && t.getPriority() == QueueToken.PRIORITY_EMERGENCY ? "EMERGENCY" : "NORMAL");
                    m.put("status", t.getQueueStatus());
                    m.put("createdAt", t.getAddedDatetime() != null ? t.getAddedDatetime().toInstant().toString() : null);
                    return m;
                })
                .toList();
    }

    /** Counter wait-time estimation (M27): computes average wait from today's called tokens (fallback 5 min/patient). */
    @Transactional(readOnly = true)
    public Map<String, Object> waitTime(long counterId) {
        Counter c = counterRepository.findById(counterId)
                .orElseThrow(() -> new QueueNotFoundException("NOT_FOUND", "Counter not found: " + counterId));
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        long waiting = c.getDepartmentId() != null
                ? tokenRepository.countByQueueDateAndDepartmentIdAndQueueStatus(today, c.getDepartmentId(), QueueToken.WAITING)
                : tokenRepository.countByQueueDateAndQueueStatus(today, QueueToken.WAITING);
        List<QueueToken> served = tokenRepository.findByQueueDateAndCounterIdAndStatusTrueOrderByIdAsc(today, counterId);
        long totalMins = 0L;
        long samples = 0L;
        for (QueueToken t : served) {
            if (t.getCalledAt() != null && t.getAddedDatetime() != null) {
                long diffMin = Math.max(1L, (t.getCalledAt().getTime() - t.getAddedDatetime().getTime()) / 60000L);
                totalMins += diffMin;
                samples++;
            }
        }
        long avgWait = samples > 0 ? Math.max(1L, Math.round((double) totalMins / samples)) : 5L;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("counterId", counterId);
        out.put("avgWaitMinutes", avgWait);
        out.put("currentWaiting", waiting);
        out.put("estimatedWaitMinutes", waiting * avgWait);
        return out;
    }

    /** Explicitly call a specific waiting token (M27). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public QueueToken callToken(long tokenId, Long counterId) {
        QueueToken t = requireTransition(tokenId, QueueToken.WAITING, "call");
        if (counterId != null) {
            t.setCounterId(counterId);
        }
        t.setQueueStatus(QueueToken.CALLED);
        Timestamp now = Timestamp.from(Instant.now());
        t.setCalledAt(now);
        t.setUpdatedBy(AUDIT_ACTOR_ID);
        t.setUpdatedDatetime(now);
        return tokenRepository.save(t);
    }

    // ---------------------------------------------------------------- masters

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Counter createCounter(JsonNode payload, Long unitId) {
        Counter c = bind(payload, Counter.class);
        if (c.getCode() == null || c.getCode().isBlank() || c.getName() == null || c.getName().isBlank()) {
            throw new InvalidQueueRequestException("BEXA003", "code and name are required");
        }
        c.setId(nextId("counter_seq"));
        if (c.getStatus() == null) {
            c.setStatus(true);
        }
        if (unitId != null) {
            c.setUnitId(unitId);
        }
        c.setSynchronizedd(false);
        c.setAddedBy(AUDIT_ACTOR_ID);
        c.setAddedDatetime(Timestamp.from(Instant.now()));
        return counterRepository.save(c);
    }

    @Transactional(readOnly = true)
    public List<Counter> listCounters(Boolean activeOnly) {
        return Boolean.TRUE.equals(activeOnly)
                ? counterRepository.findByStatusTrueOrderByIdAsc()
                : counterRepository.findAll();
    }

    // ---------------------------------------------------------------- helpers

    private QueueToken requireTransition(Long tokenId, short expected, String action) {
        QueueToken t = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new QueueNotFoundException("NOT_FOUND", "Token not found"));
        if (!Boolean.TRUE.equals(t.getStatus())) {
            throw new InvalidQueueRequestException("BEXA003", "Invalid input data !");
        }
        if (t.getQueueStatus() != expected) {
            throw new InvalidQueueRequestException("BEXA003",
                    "Cannot " + action + " token in status " + t.getQueueStatus());
        }
        return t;
    }

    /** Daily-reset counter bump inside the caller's transaction (IMP-DEC-033 pattern). */
    private long nextDailyNo(LocalDate date) {
        em.createNativeQuery("""
                INSERT INTO ihms_queue.daily_counter (counter_date, last_no) VALUES (:d, 0)
                ON CONFLICT (counter_date) DO NOTHING
                """)
                .setParameter("d", date)
                .executeUpdate();
        Object r = em.createNativeQuery(
                        "UPDATE ihms_queue.daily_counter SET last_no = last_no + 1 WHERE counter_date = :d RETURNING last_no")
                .setParameter("d", date)
                .getSingleResult();
        return ((Number) r).longValue();
    }

    private long nextId(String sequenceName) {
        return ((Number) em.createNativeQuery("SELECT nextval('ihms_queue.\"" + sequenceName + "\"')")
                .getSingleResult()).longValue();
    }

    private Map<String, Object> toSummary(QueueToken t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("tokenNo", t.getTokenNo());
        m.put("patientId", t.getPatientId());
        m.put("doctorId", t.getDoctorId());
        m.put("appointmentId", t.getAppointmentId());
        m.put("encounterId", t.getEncounterId());
        m.put("cabin", t.getCabin());
        m.put("departmentId", t.getDepartmentId());
        m.put("counterId", t.getCounterId());
        m.put("priority", t.getPriority());
        m.put("queueStatus", t.getQueueStatus());
        return m;
    }

    private <T> T bind(JsonNode payload, Class<T> type) {
        if (payload == null || payload.isNull() || payload.isMissingNode()) {
            throw new InvalidQueueRequestException("BEXA003", "Invalid input data !");
        }
        try {
            return objectMapper.treeToValue(payload, type);
        } catch (Exception e) {
            throw new InvalidQueueRequestException("BEXA003", "Invalid input data !");
        }
    }

    private Long fieldAsLong(JsonNode payload, String field) {
        if (payload == null || payload.isNull() || !payload.hasNonNull(field)) {
            return null;
        }
        try {
            return payload.get(field).asLong();
        } catch (Exception e) {
            throw new InvalidQueueRequestException("BEXA003", "Invalid input data !");
        }
    }
}
