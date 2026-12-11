package com.hims.nursing.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.adt.domain.model.Admission;
import com.hims.adt.domain.repository.AdmissionRepository;
import com.hims.nursing.application.exceptions.InvalidNursingRequestException;
import com.hims.nursing.application.exceptions.NursingResourceNotFoundException;
import com.hims.nursing.domain.model.CareGoal;
import com.hims.nursing.domain.model.CareIntervention;
import com.hims.nursing.domain.model.CarePlan;
import com.hims.nursing.domain.model.NurseTask;
import com.hims.nursing.domain.repository.CareGoalRepository;
import com.hims.nursing.domain.repository.CareInterventionRepository;
import com.hims.nursing.domain.repository.CarePlanRepository;
import com.hims.nursing.domain.repository.NurseTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * M26 Worklist & Care Plan Goals/Interventions service.
 * Bridges nursing tasks (per-admission and per-patient via adt admissions)
 * and structured care-plan goals & interventions.
 */
@Service
public class CareWorklistExtensionsService {

    private static final long ACTOR = 1L;
    private static final Set<String> GOAL_STATUSES = Set.of("NOT_STARTED", "IN_PROGRESS", "ACHIEVED", "DISCONTINUED");
    private static final Set<String> INTERVENTION_STATUSES = Set.of("SCHEDULED", "IN_PROGRESS", "COMPLETED", "SKIPPED", "CANCELLED");

    private final NurseTaskRepository taskRepo;
    private final CarePlanRepository carePlanRepo;
    private final CareGoalRepository goalRepo;
    private final CareInterventionRepository interventionRepo;
    private final AdmissionRepository admissionRepo;
    private final NursingChartingService nursingService;

    public CareWorklistExtensionsService(
            NurseTaskRepository taskRepo,
            CarePlanRepository carePlanRepo,
            CareGoalRepository goalRepo,
            CareInterventionRepository interventionRepo,
            AdmissionRepository admissionRepo,
            NursingChartingService nursingService) {
        this.taskRepo = taskRepo;
        this.carePlanRepo = carePlanRepo;
        this.goalRepo = goalRepo;
        this.interventionRepo = interventionRepo;
        this.admissionRepo = admissionRepo;
        this.nursingService = nursingService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> tasksByAdmission(long admissionId) {
        Long patientId = admissionRepo.findById(admissionId).map(Admission::getPatientId).orElse(0L);
        return taskRepo.findByAdmissionIdOrderByIdDesc(admissionId).stream()
                .map(t -> toTaskDto(t, patientId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> tasksByPatient(long patientId) {
        List<Admission> admissions = admissionRepo.search(patientId, false);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Admission adm : admissions) {
            for (NurseTask t : taskRepo.findByAdmissionIdOrderByIdDesc(adm.getAdmissionId())) {
                out.add(toTaskDto(t, patientId));
            }
        }
        return out;
    }

    @Transactional
    public Map<String, Object> updateTaskStatus(long taskId, String statusRaw) {
        if (statusRaw == null || statusRaw.isBlank()) {
            throw new InvalidNursingRequestException("BEXA003", "status is required");
        }
        String norm = statusRaw.trim().toUpperCase(Locale.ROOT);
        NurseTask updated = switch (norm) {
            case "COMPLETED", "2" -> nursingService.completeTask(taskId, ACTOR);
            case "CANCELLED", "3" -> nursingService.cancelTask(taskId);
            default -> taskRepo.findById(taskId)
                    .orElseThrow(() -> new NursingResourceNotFoundException("NOT_FOUND", "Task not found: " + taskId));
        };
        Long patientId = admissionRepo.findById(updated.getAdmissionId()).map(Admission::getPatientId).orElse(0L);
        return toTaskDto(updated, patientId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCarePlanDetail(long carePlanId) {
        CarePlan cp = carePlanRepo.findById(carePlanId)
                .orElseThrow(() -> new NursingResourceNotFoundException("NOT_FOUND", "Care plan not found: " + carePlanId));
        Long patientId = admissionRepo.findById(cp.getAdmissionId()).map(Admission::getPatientId).orElse(0L);
        List<Map<String, Object>> goals = goalRepo.findByCarePlanIdOrderByGoalIdAsc(carePlanId).stream()
                .map(this::toGoalDto).toList();
        List<Map<String, Object>> interventions = interventionRepo.findByCarePlanIdOrderByInterventionIdAsc(carePlanId).stream()
                .map(this::toInterventionDto).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("carePlanId", cp.getCarePlanId());
        out.put("admissionId", cp.getAdmissionId());
        out.put("patientId", patientId);
        out.put("title", cp.getNursingDiagnosis());
        out.put("description", cp.getGoal());
        out.put("goals", goals);
        out.put("interventions", interventions);
        out.put("resolved", cp.getStatusCode() != null && cp.getStatusCode() == CarePlan.STATUS_RESOLVED);
        out.put("createdAt", cp.getAddedDatetime() != null ? cp.getAddedDatetime().toInstant().toString() : null);
        return out;
    }

    @Transactional
    public Map<String, Object> createGoal(long carePlanId, JsonNode body) {
        carePlanRepo.findById(carePlanId)
                .orElseThrow(() -> new NursingResourceNotFoundException("NOT_FOUND", "Care plan not found: " + carePlanId));
        String text = body == null ? null : body.path("goalText").asText(null);
        if (text == null || text.isBlank()) {
            throw new InvalidNursingRequestException("BEXA003", "goalText is required");
        }
        String status = validateStatus(body.path("status").asText("IN_PROGRESS"), GOAL_STATUSES, "goal status");
        CareGoal g = new CareGoal();
        g.setGoalId(goalRepo.nextId());
        g.setCarePlanId(carePlanId);
        g.setGoalText(text.trim());
        g.setGoalStatus(status);
        String td = body.path("targetDate").asText(null);
        if (td != null && !td.isBlank()) {
            g.setTargetDate(Date.valueOf(td.trim().substring(0, 10)));
        }
        Timestamp ts = Timestamp.from(Instant.now());
        if ("ACHIEVED".equals(status)) g.setAchievedAt(ts);
        g.setAddedBy(ACTOR); g.setAddedDatetime(ts);
        g.setUpdatedBy(ACTOR); g.setUpdatedDatetime(ts);
        return toGoalDto(goalRepo.save(g));
    }

    @Transactional
    public Map<String, Object> updateGoalStatus(long goalId, String statusRaw) {
        CareGoal g = goalRepo.findById(goalId)
                .orElseThrow(() -> new NursingResourceNotFoundException("NOT_FOUND", "Care goal not found: " + goalId));
        String status = validateStatus(statusRaw, GOAL_STATUSES, "goal status");
        Timestamp ts = Timestamp.from(Instant.now());
        g.setGoalStatus(status);
        if ("ACHIEVED".equals(status)) g.setAchievedAt(ts);
        g.setUpdatedBy(ACTOR); g.setUpdatedDatetime(ts);
        return toGoalDto(goalRepo.save(g));
    }

    @Transactional
    public Map<String, Object> createIntervention(long carePlanId, JsonNode body) {
        carePlanRepo.findById(carePlanId)
                .orElseThrow(() -> new NursingResourceNotFoundException("NOT_FOUND", "Care plan not found: " + carePlanId));
        String text = body == null ? null : body.path("interventionText").asText(null);
        if (text == null || text.isBlank()) {
            throw new InvalidNursingRequestException("BEXA003", "interventionText is required");
        }
        String status = validateStatus(body.path("status").asText("SCHEDULED"), INTERVENTION_STATUSES, "intervention status");
        CareIntervention iv = new CareIntervention();
        iv.setInterventionId(interventionRepo.nextId());
        iv.setCarePlanId(carePlanId);
        iv.setInterventionText(text.trim());
        iv.setInterventionStatus(status);
        if (body.hasNonNull("assignedTo")) iv.setAssignedTo(body.path("assignedTo").asLong());
        Timestamp ts = Timestamp.from(Instant.now());
        if ("COMPLETED".equals(status)) iv.setCompletedAt(ts);
        iv.setAddedBy(ACTOR); iv.setAddedDatetime(ts);
        iv.setUpdatedBy(ACTOR); iv.setUpdatedDatetime(ts);
        return toInterventionDto(interventionRepo.save(iv));
    }

    @Transactional
    public Map<String, Object> updateInterventionStatus(long interventionId, String statusRaw) {
        CareIntervention iv = interventionRepo.findById(interventionId)
                .orElseThrow(() -> new NursingResourceNotFoundException("NOT_FOUND", "Intervention not found: " + interventionId));
        String status = validateStatus(statusRaw, INTERVENTION_STATUSES, "intervention status");
        Timestamp ts = Timestamp.from(Instant.now());
        iv.setInterventionStatus(status);
        if ("COMPLETED".equals(status)) iv.setCompletedAt(ts);
        iv.setUpdatedBy(ACTOR); iv.setUpdatedDatetime(ts);
        return toInterventionDto(interventionRepo.save(iv));
    }

    private Map<String, Object> toTaskDto(NurseTask t, Long patientId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("taskId", t.getId());
        m.put("admissionId", t.getAdmissionId());
        m.put("patientId", patientId);
        m.put("taskType", t.getFrequency() != null ? t.getFrequency() : "NURSING");
        m.put("description", t.getTaskDesc());
        m.put("priority", "ROUTINE");
        m.put("status", mapTaskStatus(t.getTaskStatus()));
        m.put("dueTime", t.getDueAt() != null ? t.getDueAt().toInstant().toString() : null);
        m.put("completedAt", t.getCompletedAt() != null ? t.getCompletedAt().toInstant().toString() : null);
        m.put("createdAt", t.getAddedDatetime() != null ? t.getAddedDatetime().toInstant().toString() : null);
        return m;
    }

    private Map<String, Object> toGoalDto(CareGoal g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("goalId", g.getGoalId());
        m.put("carePlanId", g.getCarePlanId());
        m.put("goalText", g.getGoalText());
        m.put("status", g.getGoalStatus());
        m.put("targetDate", g.getTargetDate() != null ? g.getTargetDate().toString() : null);
        m.put("achievedAt", g.getAchievedAt() != null ? g.getAchievedAt().toInstant().toString() : null);
        m.put("createdAt", g.getAddedDatetime() != null ? g.getAddedDatetime().toInstant().toString() : null);
        return m;
    }

    private Map<String, Object> toInterventionDto(CareIntervention iv) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("interventionId", iv.getInterventionId());
        m.put("carePlanId", iv.getCarePlanId());
        m.put("interventionText", iv.getInterventionText());
        m.put("status", iv.getInterventionStatus());
        m.put("scheduledTime", iv.getScheduledTime() != null ? iv.getScheduledTime().toInstant().toString() : null);
        m.put("assignedTo", iv.getAssignedTo());
        m.put("completedAt", iv.getCompletedAt() != null ? iv.getCompletedAt().toInstant().toString() : null);
        m.put("createdAt", iv.getAddedDatetime() != null ? iv.getAddedDatetime().toInstant().toString() : null);
        return m;
    }

    private static String mapTaskStatus(Short code) {
        if (code == null) return "PENDING";
        return switch (code) {
            case 2 -> "COMPLETED";
            case 3 -> "CANCELLED";
            default -> "PENDING";
        };
    }

    private static String validateStatus(String raw, Set<String> allowed, String label) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidNursingRequestException("BEXA003", label + " is required");
        }
        String norm = raw.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(norm)) {
            throw new InvalidNursingRequestException("BEXA003", "Invalid " + label + ": " + raw);
        }
        return norm;
    }
}
