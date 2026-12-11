package com.hims.adt.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

@Entity
@Table(name = "t_bed_auto_charge_log", schema = "ihms_adt")
public class BedAutoChargeLog {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "admission_id", nullable = false)
    private Long admissionId;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "bed_id", nullable = false)
    private Long bedId;

    @Column(name = "ward_id", nullable = false)
    private Long wardId;

    @Column(name = "charge_date", nullable = false)
    private Date chargeDate;

    @Column(name = "bed_category", length = 32)
    private String bedCategory;

    @Column(name = "daily_rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "event_id", nullable = false, length = 64)
    private String eventId;

    @Column(name = "charged_at", nullable = false)
    private Timestamp chargedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAdmissionId() { return admissionId; }
    public void setAdmissionId(Long admissionId) { this.admissionId = admissionId; }
    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }
    public Long getBedId() { return bedId; }
    public void setBedId(Long bedId) { this.bedId = bedId; }
    public Long getWardId() { return wardId; }
    public void setWardId(Long wardId) { this.wardId = wardId; }
    public Date getChargeDate() { return chargeDate; }
    public void setChargeDate(Date chargeDate) { this.chargeDate = chargeDate; }
    public String getBedCategory() { return bedCategory; }
    public void setBedCategory(String bedCategory) { this.bedCategory = bedCategory; }
    public BigDecimal getDailyRate() { return dailyRate; }
    public void setDailyRate(BigDecimal dailyRate) { this.dailyRate = dailyRate; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public Timestamp getChargedAt() { return chargedAt; }
    public void setChargedAt(Timestamp chargedAt) { this.chargedAt = chargedAt; }
}
