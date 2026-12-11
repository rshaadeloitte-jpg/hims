package com.hims.nursing.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "t_care_intervention", schema = "ihms_nursing")
public class CareIntervention {

    @Id
    @Column(name = "intervention_id")
    private Long interventionId;

    @Column(name = "care_plan_id", nullable = false)
    private Long carePlanId;

    @Column(name = "intervention_text", nullable = false, length = 500)
    private String interventionText;

    @Column(name = "intervention_status", nullable = false, length = 24)
    private String interventionStatus = "SCHEDULED";

    @Column(name = "scheduled_time")
    private Timestamp scheduledTime;

    @Column(name = "assigned_to")
    private Long assignedTo;

    @Column(name = "completed_at")
    private Timestamp completedAt;

    @Column(name = "added_by")
    private Long addedBy;

    @Column(name = "added_datetime")
    private Timestamp addedDatetime;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_datetime")
    private Timestamp updatedDatetime;

    public Long getInterventionId() { return interventionId; }
    public void setInterventionId(Long interventionId) { this.interventionId = interventionId; }
    public Long getCarePlanId() { return carePlanId; }
    public void setCarePlanId(Long carePlanId) { this.carePlanId = carePlanId; }
    public String getInterventionText() { return interventionText; }
    public void setInterventionText(String interventionText) { this.interventionText = interventionText; }
    public String getInterventionStatus() { return interventionStatus; }
    public void setInterventionStatus(String interventionStatus) { this.interventionStatus = interventionStatus; }
    public Timestamp getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(Timestamp scheduledTime) { this.scheduledTime = scheduledTime; }
    public Long getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Long assignedTo) { this.assignedTo = assignedTo; }
    public Timestamp getCompletedAt() { return completedAt; }
    public void setCompletedAt(Timestamp completedAt) { this.completedAt = completedAt; }
    public Long getAddedBy() { return addedBy; }
    public void setAddedBy(Long addedBy) { this.addedBy = addedBy; }
    public Timestamp getAddedDatetime() { return addedDatetime; }
    public void setAddedDatetime(Timestamp addedDatetime) { this.addedDatetime = addedDatetime; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public Timestamp getUpdatedDatetime() { return updatedDatetime; }
    public void setUpdatedDatetime(Timestamp updatedDatetime) { this.updatedDatetime = updatedDatetime; }
}
