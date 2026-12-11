package com.hims.lab.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.sql.Timestamp;

@Entity
@Table(name = "t_lab_test_master", schema = "ihms_lab")
public class LabTestMaster {

    @Id
    @Column(name = "test_id")
    private Long testId;

    @Column(name = "test_code", nullable = false, length = 32)
    private String testCode;

    @Column(name = "test_name", nullable = false, length = 200)
    private String testName;

    @Column(name = "department", nullable = false, length = 64)
    private String department;

    @Column(name = "sample_type", nullable = false, length = 64)
    private String sampleType;

    @Column(name = "container_type", nullable = false, length = 64)
    private String containerType;

    @Column(name = "turnaround_time", nullable = false)
    private Integer turnaroundTime = 4;

    @Column(name = "rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal rate = BigDecimal.ZERO;

    @Column(name = "is_outsourced", nullable = false)
    private Boolean isOutsourced = false;

    @Column(name = "reference_range", length = 120)
    private String referenceRange;

    @Column(name = "critical_low", precision = 12, scale = 4)
    private BigDecimal criticalLow;

    @Column(name = "critical_high", precision = 12, scale = 4)
    private BigDecimal criticalHigh;

    @Column(name = "normal_low", precision = 12, scale = 4)
    private BigDecimal normalLow;

    @Column(name = "normal_high", precision = 12, scale = 4)
    private BigDecimal normalHigh;

    @Column(name = "unit", length = 32)
    private String unit;

    @Column(name = "status", nullable = false)
    private Boolean status = true;

    @Column(name = "added_datetime")
    private Timestamp addedDatetime;

    public Long getTestId() { return testId; }
    public void setTestId(Long testId) { this.testId = testId; }
    public String getTestCode() { return testCode; }
    public void setTestCode(String testCode) { this.testCode = testCode; }
    public String getTestName() { return testName; }
    public void setTestName(String testName) { this.testName = testName; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getSampleType() { return sampleType; }
    public void setSampleType(String sampleType) { this.sampleType = sampleType; }
    public String getContainerType() { return containerType; }
    public void setContainerType(String containerType) { this.containerType = containerType; }
    public Integer getTurnaroundTime() { return turnaroundTime; }
    public void setTurnaroundTime(Integer turnaroundTime) { this.turnaroundTime = turnaroundTime; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public Boolean getIsOutsourced() { return isOutsourced; }
    public void setIsOutsourced(Boolean isOutsourced) { this.isOutsourced = isOutsourced; }
    public String getReferenceRange() { return referenceRange; }
    public void setReferenceRange(String referenceRange) { this.referenceRange = referenceRange; }
    public BigDecimal getCriticalLow() { return criticalLow; }
    public void setCriticalLow(BigDecimal criticalLow) { this.criticalLow = criticalLow; }
    public BigDecimal getCriticalHigh() { return criticalHigh; }
    public void setCriticalHigh(BigDecimal criticalHigh) { this.criticalHigh = criticalHigh; }
    public BigDecimal getNormalLow() { return normalLow; }
    public void setNormalLow(BigDecimal normalLow) { this.normalLow = normalLow; }
    public BigDecimal getNormalHigh() { return normalHigh; }
    public void setNormalHigh(BigDecimal normalHigh) { this.normalHigh = normalHigh; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public Boolean getStatus() { return status; }
    public void setStatus(Boolean status) { this.status = status; }
    public Timestamp getAddedDatetime() { return addedDatetime; }
    public void setAddedDatetime(Timestamp addedDatetime) { this.addedDatetime = addedDatetime; }
}
