package com.hims.reference.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Entity
@Table(name = "health_plan_master", schema = "ihms_master")
public class HealthPlanMaster {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "unit_id")
    private Long unitId;

    @Column(name = "status", nullable = false)
    private Boolean activeFlag = true;

    @Column(name = "created_unit_id")
    private Long createdunitid;

    @Column(name = "updated_unit_id")
    private Long updatedunitid;

    @Column(name = "added_by")
    private Long addedby;

    @Column(name = "added_datetime")
    private Timestamp addeddatetime;

    @Column(name = "updated_by")
    private Long updatedby;

    @Column(name = "updated_datetime")
    private Timestamp updateddatetime;

    @Column(name = "synchronized", nullable = false)
    private Boolean synchronizedd = false;

    @Column(name = "plan_code", nullable = false, length = 64)
    private String planCode;

    @Column(name = "plan_name", nullable = false, length = 200)
    private String planName;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "coverage_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal coveragePercent = new BigDecimal("100.00");

    @Column(name = "max_coverage_amount", precision = 14, scale = 2)
    private BigDecimal maxCoverageAmount;

    @Column(name = "exclusions_json", nullable = false, columnDefinition = "TEXT")
    private String exclusionsJson = "[]";

    @Column(name = "is_gender_specific", nullable = false)
    private Boolean isGenderSpecific = false;

    @Column(name = "gender_id")
    private Long genderId;

    @Column(name = "is_card_no_needed", nullable = false)
    private Boolean isCardNoNeeded = false;

    @Column(name = "is_free", nullable = false)
    private Boolean isFree = false;

    @Column(name = "is_age_required", nullable = false)
    private Boolean isAgeRequired = false;

    @Column(name = "from_age")
    private Integer fromAge;

    @Column(name = "to_age")
    private Integer toAge;

    @Column(name = "doc_status", nullable = false, length = 16)
    private String docStatus = "ACTIVE";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public Boolean getActiveFlag() { return activeFlag; }
    public void setActiveFlag(Boolean activeFlag) { this.activeFlag = activeFlag; }
    public Long getCreatedunitid() { return createdunitid; }
    public void setCreatedunitid(Long createdunitid) { this.createdunitid = createdunitid; }
    public Long getUpdatedunitid() { return updatedunitid; }
    public void setUpdatedunitid(Long updatedunitid) { this.updatedunitid = updatedunitid; }
    public Long getAddedby() { return addedby; }
    public void setAddedby(Long addedby) { this.addedby = addedby; }
    public Timestamp getAddeddatetime() { return addeddatetime; }
    public void setAddeddatetime(Timestamp addeddatetime) { this.addeddatetime = addeddatetime; }
    public Long getUpdatedby() { return updatedby; }
    public void setUpdatedby(Long updatedby) { this.updatedby = updatedby; }
    public Timestamp getUpdateddatetime() { return updateddatetime; }
    public void setUpdateddatetime(Timestamp updateddatetime) { this.updateddatetime = updateddatetime; }
    public Boolean getSynchronizedd() { return synchronizedd; }
    public void setSynchronizedd(Boolean synchronizedd) { this.synchronizedd = synchronizedd; }
    public String getPlanCode() { return planCode; }
    public void setPlanCode(String planCode) { this.planCode = planCode; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }
    public BigDecimal getCoveragePercent() { return coveragePercent; }
    public void setCoveragePercent(BigDecimal coveragePercent) { this.coveragePercent = coveragePercent; }
    public BigDecimal getMaxCoverageAmount() { return maxCoverageAmount; }
    public void setMaxCoverageAmount(BigDecimal maxCoverageAmount) { this.maxCoverageAmount = maxCoverageAmount; }
    public String getExclusionsJson() { return exclusionsJson; }
    public void setExclusionsJson(String exclusionsJson) { this.exclusionsJson = exclusionsJson; }
    public Boolean getIsGenderSpecific() { return isGenderSpecific; }
    public void setIsGenderSpecific(Boolean isGenderSpecific) { this.isGenderSpecific = isGenderSpecific; }
    public Long getGenderId() { return genderId; }
    public void setGenderId(Long genderId) { this.genderId = genderId; }
    public Boolean getIsCardNoNeeded() { return isCardNoNeeded; }
    public void setIsCardNoNeeded(Boolean isCardNoNeeded) { this.isCardNoNeeded = isCardNoNeeded; }
    public Boolean getIsFree() { return isFree; }
    public void setIsFree(Boolean isFree) { this.isFree = isFree; }
    public Boolean getIsAgeRequired() { return isAgeRequired; }
    public void setIsAgeRequired(Boolean isAgeRequired) { this.isAgeRequired = isAgeRequired; }
    public Integer getFromAge() { return fromAge; }
    public void setFromAge(Integer fromAge) { this.fromAge = fromAge; }
    public Integer getToAge() { return toAge; }
    public void setToAge(Integer toAge) { this.toAge = toAge; }
    public String getDocStatus() { return docStatus; }
    public void setDocStatus(String docStatus) { this.docStatus = docStatus; }
}
