package com.hims.ordering.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "external_order_detail", schema = "ihms_ordering")
public class ExternalOrderDetail {

    @Id
    @Column(name = "id")
    private Long id;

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

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "patient_id")
    private Long patientId;

    @Column(name = "service_id")
    private Long serviceId;

    @Column(name = "opd_ipd")
    private Short opdIpd;

    @Column(name = "opd_ipd_id")
    private Long opdIpdId;

    @Column(name = "specialization_id")
    private Long specializationId;

    @Column(name = "external_lab_name", nullable = false, length = 200)
    private String externalLabName;

    @Column(name = "external_lab_code", length = 64)
    private String externalLabCode;

    @Column(name = "test_name", nullable = false, length = 200)
    private String testName;

    @Column(name = "test_code", length = 64)
    private String testCode;

    @Column(name = "sample_type", length = 64)
    private String sampleType;

    @Column(name = "instructions", length = 500)
    private String instructions;

    @Column(name = "order_date")
    private Timestamp orderDate;

    @Column(name = "doc_status", nullable = false, length = 20)
    private String docStatus = "PENDING";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }
    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
    public Short getOpdIpd() { return opdIpd; }
    public void setOpdIpd(Short opdIpd) { this.opdIpd = opdIpd; }
    public Long getOpdIpdId() { return opdIpdId; }
    public void setOpdIpdId(Long opdIpdId) { this.opdIpdId = opdIpdId; }
    public Long getSpecializationId() { return specializationId; }
    public void setSpecializationId(Long specializationId) { this.specializationId = specializationId; }
    public String getExternalLabName() { return externalLabName; }
    public void setExternalLabName(String externalLabName) { this.externalLabName = externalLabName; }
    public String getExternalLabCode() { return externalLabCode; }
    public void setExternalLabCode(String externalLabCode) { this.externalLabCode = externalLabCode; }
    public String getTestName() { return testName; }
    public void setTestName(String testName) { this.testName = testName; }
    public String getTestCode() { return testCode; }
    public void setTestCode(String testCode) { this.testCode = testCode; }
    public String getSampleType() { return sampleType; }
    public void setSampleType(String sampleType) { this.sampleType = sampleType; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public Timestamp getOrderDate() { return orderDate; }
    public void setOrderDate(Timestamp orderDate) { this.orderDate = orderDate; }
    public String getDocStatus() { return docStatus; }
    public void setDocStatus(String docStatus) { this.docStatus = docStatus; }
}
