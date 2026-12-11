package com.hims.ordering.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "scwf_definition", schema = "ihms_ordering")
public class ScwfDefinition {

    @Id
    @Column(name = "scwf_id")
    private Long scwfId;

    @Column(name = "unit_id")
    private Long unitId;

    @Column(name = "status", nullable = false)
    private Boolean activeFlag = true;

    @Column(name = "added_by")
    private Long addedBy;

    @Column(name = "added_datetime")
    private Timestamp addedDatetime;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_datetime")
    private Timestamp updatedDatetime;

    @Column(name = "synchronized", nullable = false)
    private Boolean synchronizedd = false;

    @Column(name = "scwf_name", nullable = false, length = 200)
    private String scwfName;

    @Column(name = "service_type", nullable = false, length = 32)
    private String serviceType;

    @Column(name = "condition_expr", nullable = false, length = 500)
    private String conditionExpr;

    @Column(name = "steps_json", nullable = false, columnDefinition = "TEXT")
    private String stepsJson = "[]";

    @Column(name = "doc_status", nullable = false, length = 16)
    private String docStatus = "ACTIVE";

    public Long getScwfId() { return scwfId; }
    public void setScwfId(Long scwfId) { this.scwfId = scwfId; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public Boolean getActiveFlag() { return activeFlag; }
    public void setActiveFlag(Boolean activeFlag) { this.activeFlag = activeFlag; }
    public Long getAddedBy() { return addedBy; }
    public void setAddedBy(Long addedBy) { this.addedBy = addedBy; }
    public Timestamp getAddedDatetime() { return addedDatetime; }
    public void setAddedDatetime(Timestamp addedDatetime) { this.addedDatetime = addedDatetime; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public Timestamp getUpdatedDatetime() { return updatedDatetime; }
    public void setUpdatedDatetime(Timestamp updatedDatetime) { this.updatedDatetime = updatedDatetime; }
    public Boolean getSynchronizedd() { return synchronizedd; }
    public void setSynchronizedd(Boolean synchronizedd) { this.synchronizedd = synchronizedd; }
    public String getScwfName() { return scwfName; }
    public void setScwfName(String scwfName) { this.scwfName = scwfName; }
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    public String getConditionExpr() { return conditionExpr; }
    public void setConditionExpr(String conditionExpr) { this.conditionExpr = conditionExpr; }
    public String getStepsJson() { return stepsJson; }
    public void setStepsJson(String stepsJson) { this.stepsJson = stepsJson; }
    public String getDocStatus() { return docStatus; }
    public void setDocStatus(String docStatus) { this.docStatus = docStatus; }
}
