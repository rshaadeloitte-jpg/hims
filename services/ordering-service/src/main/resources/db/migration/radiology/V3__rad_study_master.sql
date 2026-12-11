-- ============================================================================
-- V3 — M16 Radiology Study Master catalog (/api/v1/radiology/studies)
-- ============================================================================
SET search_path TO ihms_rad, public;

CREATE TABLE IF NOT EXISTS ihms_rad.t_rad_study_master (
    item_id BIGINT NOT NULL,
    item_code VARCHAR(32) NOT NULL UNIQUE,
    item_name VARCHAR(200) NOT NULL,
    modality VARCHAR(16) NOT NULL CHECK (modality IN ('XRAY', 'CT', 'MRI', 'US')),
    department VARCHAR(64) NOT NULL DEFAULT 'RADIOLOGY',
    tat INTEGER NOT NULL DEFAULT 4,
    rate NUMERIC(12,2) NOT NULL DEFAULT 0,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_t_rad_study_master PRIMARY KEY (item_id)
);
CREATE SEQUENCE IF NOT EXISTS ihms_rad.t_rad_study_master_seq START WITH 100;

INSERT INTO ihms_rad.t_rad_study_master (item_id, item_code, item_name, modality, department, tat, rate)
VALUES
    (1, 'XR-CHEST', 'X-Ray Chest PA View', 'XRAY', 'RADIOLOGY', 1, 300.00),
    (2, 'XR-KNEE', 'X-Ray Knee AP & Lateral', 'XRAY', 'RADIOLOGY', 1, 350.00),
    (3, 'XR-SPINE', 'X-Ray Lumbo-Sacral Spine', 'XRAY', 'RADIOLOGY', 2, 400.00),
    (4, 'CT-BRAIN', 'CT Brain Plain (NCCT)', 'CT', 'RADIOLOGY', 4, 2200.00),
    (5, 'CT-CHEST', 'HRCT Thorax / Chest', 'CT', 'RADIOLOGY', 4, 3200.00),
    (6, 'CT-ABD', 'CECT Whole Abdomen', 'CT', 'RADIOLOGY', 6, 4500.00),
    (7, 'MRI-BRAIN', 'MRI Brain Plain', 'MRI', 'RADIOLOGY', 8, 5500.00),
    (8, 'MRI-LSPINE', 'MRI Lumbar Spine', 'MRI', 'RADIOLOGY', 8, 5800.00),
    (9, 'US-ABD', 'USG Whole Abdomen', 'US', 'RADIOLOGY', 2, 900.00),
    (10, 'US-PELVIS', 'USG Pelvis / Obstetric', 'US', 'RADIOLOGY', 2, 850.00)
ON CONFLICT (item_id) DO NOTHING;
