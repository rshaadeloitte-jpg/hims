package com.hims.ordering.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "cwf_definition", schema = "ihms_ordering")
public class CwfDefinition {

    @Id
    @Column(name = "cwf_id")
    private Long cwfId;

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

    @Column(name = "cwf_name", nullable = false, length = 200)
    private String cwfName;

    @Column(name = "service_type", nullable = false, length = 32)
    private String serviceType;

    @Column(name = "speciality_id")
    private Long specialityId;

    @Column(name = "diagnosis_id")
    private Long diagnosisId;

    @Column(name = "steps_json", nullable = false, columnDefinition = "TEXT")
    private String stepsJson = "[]";

    @Column(name = "doc_status", nullable = false, length = 16)
    private String docStatus = "ACTIVE";

    public Long getCwfId() { return cwfId; }
    public void setCwfId(Long cwfId) { this.cwfId = cwfId; }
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
    public String getCwfName() { return cwfName; }
    public void setCwfName(String cwfName) { this.cwfName = cwfName; }
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    public Long getSpecialityId() { return specialityId; }
    public void setSpecialityId(Long specialityId) { this.specialityId = specialityId; }
    public Long getDiagnosisId() { return diagnosisId; }
    public void setDiagnosisId(Long diagnosisId) { this.diagnosisId = diagnosisId; }
    public String getStepsJson() { return stepsJson; }
    public void setStepsJson(String stepsJson) { this.stepsJson = stepsJson; }
    public String getDocStatus() { return docStatus; }
    public void setDocStatus(String docStatus) { this.docStatus = docStatus; }
}
