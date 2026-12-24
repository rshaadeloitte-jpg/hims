-- ============================================================================
-- V12 — ICD-10-CM catalog, unified disease master, complaint master + mapping
-- Ports legacy M_ICD10_CM, M_DISEASEMASTER, M_COMPLAINTMASTER and
-- M_PRIMARYSYMPTOMS (complaint + ICDCODE). ICD rows are loaded by
-- platform/data-import/import_masters.py (icd10 / icd11).
-- ============================================================================
SET search_path TO ihms_master, public;

CREATE TABLE IF NOT EXISTS ihms_master.icd10_cm (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(16) NOT NULL,
    short_desc VARCHAR(100) NOT NULL,
    long_desc TEXT NOT NULL,
    is_code BOOLEAN NOT NULL,
    parent_code VARCHAR(16),
    release_version VARCHAR(64) NOT NULL,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    added_datetime TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP,
    updated_datetime TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_icd10_cm_code UNIQUE (code)
);
COMMENT ON TABLE ihms_master.icd10_cm IS 'ICD-10-CM (CDC/NCHS, public domain). is_code = billable; FALSE = category header. status = FALSE when retired by a later release.';

CREATE OR REPLACE VIEW ihms_master.disease_master AS
SELECT 'ICD10'::varchar AS coding_system, code, long_desc AS title, is_code AS selectable,
       release_version, status
FROM ihms_master.icd10_cm
UNION ALL
SELECT 'ICD11'::varchar, code, title, TRUE, release_version, status
FROM ihms_master.icd11_mms
WHERE class_kind = 'category' AND code IS NOT NULL;
COMMENT ON VIEW ihms_master.disease_master IS 'Master of diseases: every ICD-10-CM and ICD-11 MMS code.';

CREATE SEQUENCE IF NOT EXISTS ihms_master.complaint_master_seq START WITH 1;
CREATE TABLE IF NOT EXISTS ihms_master.complaint_master (
    id BIGINT NOT NULL DEFAULT nextval('ihms_master.complaint_master_seq'),
    unit_id BIGINT, status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT, updated_unit_id BIGINT, added_by BIGINT, added_datetime TIMESTAMP(3),
    updated_by BIGINT, updated_datetime TIMESTAMP(3), synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    code VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    icd_code VARCHAR(16),
    specialization_id BIGINT,
    CONSTRAINT pk_complaint_master PRIMARY KEY (id),
    CONSTRAINT uq_complaint_master_code UNIQUE (code)
);
COMMENT ON TABLE ihms_master.complaint_master IS 'Presenting complaints, shared by all units. icd_code = ICD-10-CM symptom code.';

CREATE TABLE IF NOT EXISTS ihms_master.disease_complaint_map (
    id BIGSERIAL PRIMARY KEY,
    coding_system VARCHAR(8) NOT NULL CHECK (coding_system IN ('ICD10', 'ICD11')),
    disease_code VARCHAR(16) NOT NULL,
    complaint_id BIGINT NOT NULL REFERENCES ihms_master.complaint_master (id) ON DELETE CASCADE,
    reviewed BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by VARCHAR(100),
    updated_datetime TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_disease_complaint UNIQUE (coding_system, disease_code, complaint_id)
);
COMMENT ON TABLE ihms_master.disease_complaint_map IS 'Disease to complaint. A row applies to disease_code and every code below it (E11 covers E11.9). reviewed = FALSE until a clinician confirms it.';
