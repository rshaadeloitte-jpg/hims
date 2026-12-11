package com.hims.reference.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Entity
@Table(name = "tariff_master", schema = "ihms_master")
public class TariffMaster {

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

    @Column(name = "service_id", nullable = false)
    private Long serviceId;

    @Column(name = "service_name", nullable = false, length = 200)
    private String serviceName;

    @Column(name = "service_category", nullable = false, length = 64)
    private String serviceCategory;

    @Column(name = "base_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseRate;

    @Column(name = "copay_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal copayPercent = BigDecimal.ZERO;

    @Column(name = "discount_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @Column(name = "is_bill_disc_applicable", nullable = false)
    private Boolean isBillDiscApplicable = true;

    @Column(name = "package_class", length = 50)
    private String packageClass;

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
    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public String getServiceCategory() { return serviceCategory; }
    public void setServiceCategory(String serviceCategory) { this.serviceCategory = serviceCategory; }
    public BigDecimal getBaseRate() { return baseRate; }
    public void setBaseRate(BigDecimal baseRate) { this.baseRate = baseRate; }
    public BigDecimal getCopayPercent() { return copayPercent; }
    public void setCopayPercent(BigDecimal copayPercent) { this.copayPercent = copayPercent; }
    public BigDecimal getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(BigDecimal discountPercent) { this.discountPercent = discountPercent; }
    public Boolean getIsBillDiscApplicable() { return isBillDiscApplicable; }
    public void setIsBillDiscApplicable(Boolean isBillDiscApplicable) { this.isBillDiscApplicable = isBillDiscApplicable; }
    public String getPackageClass() { return packageClass; }
    public void setPackageClass(String packageClass) { this.packageClass = packageClass; }
    public String getDocStatus() { return docStatus; }
    public void setDocStatus(String docStatus) { this.docStatus = docStatus; }
}
