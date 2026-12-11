package com.hims.reference.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Entity
@Table(name = "package_master", schema = "ihms_master")
public class PackageMaster {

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

    @Column(name = "package_code", nullable = false, length = 64)
    private String packageCode;

    @Column(name = "package_name", nullable = false, length = 200)
    private String packageName;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "total_value", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalValue;

    @Column(name = "sell_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal sellPrice;

    @Column(name = "services_json", nullable = false, columnDefinition = "TEXT")
    private String servicesJson = "[]";

    @Column(name = "plans_json", nullable = false, columnDefinition = "TEXT")
    private String plansJson = "[]";

    @Column(name = "class_rates_json", nullable = false, columnDefinition = "TEXT")
    private String classRatesJson = "[]";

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
    public String getPackageCode() { return packageCode; }
    public void setPackageCode(String packageCode) { this.packageCode = packageCode; }
    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getTotalValue() { return totalValue; }
    public void setTotalValue(BigDecimal totalValue) { this.totalValue = totalValue; }
    public BigDecimal getSellPrice() { return sellPrice; }
    public void setSellPrice(BigDecimal sellPrice) { this.sellPrice = sellPrice; }
    public String getServicesJson() { return servicesJson; }
    public void setServicesJson(String servicesJson) { this.servicesJson = servicesJson; }
    public String getPlansJson() { return plansJson; }
    public void setPlansJson(String plansJson) { this.plansJson = plansJson; }
    public String getClassRatesJson() { return classRatesJson; }
    public void setClassRatesJson(String classRatesJson) { this.classRatesJson = classRatesJson; }
    public String getDocStatus() { return docStatus; }
    public void setDocStatus(String docStatus) { this.docStatus = docStatus; }
}
