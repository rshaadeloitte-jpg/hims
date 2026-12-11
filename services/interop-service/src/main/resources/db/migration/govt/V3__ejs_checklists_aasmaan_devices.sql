-- ============================================================================
-- V3 — M36 EJS ASHA Checklist Submissions & M37 Aasmaan Devices registry
-- ============================================================================
SET search_path TO ihms_govt, public;

CREATE TABLE IF NOT EXISTS ihms_govt.t_ejs_checklist_submission (
    id BIGINT NOT NULL,
    asha_id BIGINT NOT NULL,
    beneficiary_id BIGINT,
    checklist_type VARCHAR(32) NOT NULL CHECK (checklist_type IN ('ANC', 'PNC', 'CHILD_CARE', 'IMMUNIZATION', 'GENERAL')),
    responses_json TEXT NOT NULL DEFAULT '{}',
    submitted_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    remarks VARCHAR(500),
    CONSTRAINT pk_t_ejs_checklist PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS ix_ejs_checklist_asha ON ihms_govt.t_ejs_checklist_submission (asha_id);
CREATE SEQUENCE IF NOT EXISTS ihms_govt.t_ejs_checklist_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_govt.t_aasmaan_device (
    device_id BIGINT NOT NULL,
    device_code VARCHAR(64) NOT NULL UNIQUE,
    device_name VARCHAR(200) NOT NULL,
    facility_id BIGINT,
    device_type VARCHAR(64) NOT NULL DEFAULT 'TABLET',
    assigned_worker VARCHAR(120),
    last_sync_at TIMESTAMP(3),
    doc_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE', 'MAINTENANCE')),
    added_datetime TIMESTAMP(3) DEFAULT NOW(),
    CONSTRAINT pk_t_aasmaan_device PRIMARY KEY (device_id)
);
CREATE SEQUENCE IF NOT EXISTS ihms_govt.t_aasmaan_device_seq START WITH 1;
