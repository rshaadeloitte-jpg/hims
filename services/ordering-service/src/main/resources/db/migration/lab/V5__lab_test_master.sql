-- ============================================================================
-- V5 — M15 Lab Test Master catalog (with reference ranges & critical bounds)
-- ============================================================================
SET search_path TO ihms_lab, public;

CREATE TABLE IF NOT EXISTS ihms_lab.t_lab_test_master (
    test_id BIGINT NOT NULL,
    test_code VARCHAR(32) NOT NULL UNIQUE,
    test_name VARCHAR(200) NOT NULL,
    department VARCHAR(64) NOT NULL,
    sample_type VARCHAR(64) NOT NULL,
    container_type VARCHAR(64) NOT NULL,
    turnaround_time INTEGER NOT NULL DEFAULT 4,
    rate NUMERIC(12,2) NOT NULL DEFAULT 0,
    is_outsourced BOOLEAN NOT NULL DEFAULT FALSE,
    reference_range VARCHAR(120),
    critical_low NUMERIC(12,4),
    critical_high NUMERIC(12,4),
    normal_low NUMERIC(12,4),
    normal_high NUMERIC(12,4),
    unit VARCHAR(32),
    status BOOLEAN NOT NULL DEFAULT TRUE,
    added_datetime TIMESTAMP(3) DEFAULT NOW(),
    CONSTRAINT pk_t_lab_test_master PRIMARY KEY (test_id)
);
CREATE SEQUENCE IF NOT EXISTS ihms_lab.t_lab_test_master_seq START WITH 100;

INSERT INTO ihms_lab.t_lab_test_master
    (test_id, test_code, test_name, department, sample_type, container_type, turnaround_time, rate, is_outsourced, reference_range, critical_low, critical_high, normal_low, normal_high, unit)
VALUES
    (1, 'CBC', 'Complete Blood Count (Hemoglobin)', 'HEMATOLOGY', 'Whole Blood', 'EDTA Purple Top', 2, 250.00, FALSE, '12.0 - 17.0', 7.0, 20.0, 12.0, 17.0, 'g/dL'),
    (2, 'FBS', 'Fasting Blood Sugar', 'BIOCHEMISTRY', 'Plasma', 'Fluoride Grey Top', 2, 120.00, FALSE, '70 - 100', 50.0, 400.0, 70.0, 100.0, 'mg/dL'),
    (3, 'HBA1C', 'Glycosylated Hemoglobin (HbA1c)', 'BIOCHEMISTRY', 'Whole Blood', 'EDTA Purple Top', 4, 450.00, FALSE, '4.0 - 5.6', NULL, 12.0, 4.0, 5.6, '%'),
    (4, 'LFT', 'Liver Function Test (Total Bilirubin)', 'BIOCHEMISTRY', 'Serum', 'SST Yellow Top', 4, 550.00, FALSE, '0.2 - 1.2', NULL, 15.0, 0.2, 1.2, 'mg/dL'),
    (5, 'RFT', 'Renal Function Test (Serum Creatinine)', 'BIOCHEMISTRY', 'Serum', 'SST Yellow Top', 4, 500.00, FALSE, '0.6 - 1.3', NULL, 7.0, 0.6, 1.3, 'mg/dL'),
    (6, 'ELEC', 'Serum Electrolytes (Potassium)', 'BIOCHEMISTRY', 'Serum', 'SST Yellow Top', 2, 400.00, FALSE, '3.5 - 5.1', 2.5, 6.5, 3.5, 5.1, 'mEq/L'),
    (7, 'LIPID', 'Lipid Profile (Total Cholesterol)', 'BIOCHEMISTRY', 'Serum', 'SST Yellow Top', 6, 600.00, FALSE, '< 200', NULL, NULL, 0.0, 200.0, 'mg/dL'),
    (8, 'TSH', 'Thyroid Stimulating Hormone (TSH)', 'IMMUNOLOGY', 'Serum', 'SST Yellow Top', 6, 350.00, FALSE, '0.4 - 4.5', NULL, NULL, 0.4, 4.5, 'uIU/mL'),
    (9, 'TROP', 'Troponin-I Quantitative', 'BIOCHEMISTRY', 'Serum', 'SST Yellow Top', 1, 800.00, FALSE, '< 0.04', NULL, 0.4, 0.0, 0.04, 'ng/mL'),
    (10, 'URINE', 'Urine Routine & Microscopy', 'CLINICAL_PATHOLOGY', 'Urine', 'Sterile Container', 2, 150.00, FALSE, 'Normal', NULL, NULL, NULL, NULL, NULL),
    (11, 'DENGUE', 'Dengue NS1 Antigen', 'MICROBIOLOGY', 'Serum', 'SST Yellow Top', 4, 650.00, FALSE, 'Negative', NULL, NULL, NULL, NULL, NULL),
    (12, 'RTPCR', 'COVID-19 RT-PCR', 'MOLECULAR', 'Nasopharyngeal Swab', 'VTM Tube', 12, 500.00, TRUE, 'Negative', NULL, NULL, NULL, NULL, NULL)
ON CONFLICT (test_id) DO NOTHING;
