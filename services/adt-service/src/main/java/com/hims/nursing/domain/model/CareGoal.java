package com.hims.nursing.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Date;
import java.sql.Timestamp;

@Entity
@Table(name = "t_care_goal", schema = "ihms_nursing")
public class CareGoal {

    @Id
    @Column(name = "goal_id")
    private Long goalId;

    @Column(name = "care_plan_id", nullable = false)
    private Long carePlanId;

    @Column(name = "goal_text", nullable = false, length = 500)
    private String goalText;

    @Column(name = "goal_status", nullable = false, length = 24)
    private String goalStatus = "IN_PROGRESS";

    @Column(name = "target_date")
    private Date targetDate;

    @Column(name = "achieved_at")
    private Timestamp achievedAt;

    @Column(name = "added_by")
    private Long addedBy;

    @Column(name = "added_datetime")
    private Timestamp addedDatetime;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_datetime")
    private Timestamp updatedDatetime;

    public Long getGoalId() { return goalId; }
    public void setGoalId(Long goalId) { this.goalId = goalId; }
    public Long getCarePlanId() { return carePlanId; }
    public void setCarePlanId(Long carePlanId) { this.carePlanId = carePlanId; }
    public String getGoalText() { return goalText; }
    public void setGoalText(String goalText) { this.goalText = goalText; }
    public String getGoalStatus() { return goalStatus; }
    public void setGoalStatus(String goalStatus) { this.goalStatus = goalStatus; }
    public Date getTargetDate() { return targetDate; }
    public void setTargetDate(Date targetDate) { this.targetDate = targetDate; }
    public Timestamp getAchievedAt() { return achievedAt; }
    public void setAchievedAt(Timestamp achievedAt) { this.achievedAt = achievedAt; }
    public Long getAddedBy() { return addedBy; }
    public void setAddedBy(Long addedBy) { this.addedBy = addedBy; }
    public Timestamp getAddedDatetime() { return addedDatetime; }
    public void setAddedDatetime(Timestamp addedDatetime) { this.addedDatetime = addedDatetime; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public Timestamp getUpdatedDatetime() { return updatedDatetime; }
    public void setUpdatedDatetime(Timestamp updatedDatetime) { this.updatedDatetime = updatedDatetime; }
}
