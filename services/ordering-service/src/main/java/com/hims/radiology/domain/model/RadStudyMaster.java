package com.hims.radiology.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "t_rad_study_master", schema = "ihms_rad")
public class RadStudyMaster {

    @Id
    @Column(name = "item_id")
    private Long itemId;

    @Column(name = "item_code", nullable = false, length = 32)
    private String itemCode;

    @Column(name = "item_name", nullable = false, length = 200)
    private String itemName;

    @Column(name = "modality", nullable = false, length = 16)
    private String modality;

    @Column(name = "department", nullable = false, length = 64)
    private String department = "RADIOLOGY";

    @Column(name = "tat", nullable = false)
    private Integer tat = 4;

    @Column(name = "rate", nullable = false, precision = 12, scale = 2)
    private BigDecimal rate = BigDecimal.ZERO;

    @Column(name = "status", nullable = false)
    private Boolean status = true;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getModality() { return modality; }
    public void setModality(String modality) { this.modality = modality; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public Integer getTat() { return tat; }
    public void setTat(Integer tat) { this.tat = tat; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public Boolean getStatus() { return status; }
    public void setStatus(Boolean status) { this.status = status; }
}
