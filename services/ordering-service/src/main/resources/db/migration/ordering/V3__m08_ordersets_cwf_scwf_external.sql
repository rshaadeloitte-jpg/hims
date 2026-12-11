-- ============================================================================
-- V3 — M08 Clinical Orders extensions: Order Sets (m_orderset parity),
-- CWF/SCWF approval workflows (T_CWFMAPPING / SCWFMapping parity), runtime
-- order workflow step tracking, and External Order Details
-- (T_EXTERNALORDERDETAILS parity).
-- ============================================================================
SET search_path TO ihms_ordering, public;

CREATE TABLE IF NOT EXISTS ihms_ordering.order_set (
    id BIGINT NOT NULL,
    unit_id BIGINT,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT,
    updated_unit_id BIGINT,
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(32) NOT NULL,
    description VARCHAR(500),
    diagnosis_id BIGINT,
    items_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT pk_order_set PRIMARY KEY (id),
    CONSTRAINT uq_order_set_unit_code UNIQUE (unit_id, code)
);
CREATE INDEX IF NOT EXISTS ix_order_set_category ON ihms_ordering.order_set (category, doc_status);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.order_set_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_ordering.cwf_definition (
    cwf_id BIGINT NOT NULL,
    unit_id BIGINT,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT,
    updated_unit_id BIGINT,
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    cwf_name VARCHAR(200) NOT NULL,
    service_type VARCHAR(32) NOT NULL,
    speciality_id BIGINT,
    diagnosis_id BIGINT,
    steps_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT pk_cwf_definition PRIMARY KEY (cwf_id)
);
CREATE INDEX IF NOT EXISTS ix_cwf_def_type ON ihms_ordering.cwf_definition (service_type, doc_status);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.cwf_definition_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_ordering.scwf_definition (
    scwf_id BIGINT NOT NULL,
    unit_id BIGINT,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT,
    updated_unit_id BIGINT,
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    scwf_name VARCHAR(200) NOT NULL,
    service_type VARCHAR(32) NOT NULL,
    condition_expr VARCHAR(500) NOT NULL,
    steps_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT pk_scwf_definition PRIMARY KEY (scwf_id)
);
CREATE INDEX IF NOT EXISTS ix_scwf_def_type ON ihms_ordering.scwf_definition (service_type, doc_status);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.scwf_definition_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_ordering.order_workflow_step (
    id BIGINT NOT NULL,
    order_id BIGINT NOT NULL REFERENCES ihms_ordering.clinical_order (order_id),
    step_id BIGINT NOT NULL,
    step_name VARCHAR(200) NOT NULL,
    step_order INTEGER NOT NULL,
    role VARCHAR(32) NOT NULL,
    is_mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    step_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (step_status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'SKIPPED', 'REJECTED')),
    assigned_to VARCHAR(120),
    completed_at TIMESTAMP(3),
    completed_by VARCHAR(120),
    remarks VARCHAR(500),
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    CONSTRAINT pk_order_workflow_step PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS ix_order_wf_step_order ON ihms_ordering.order_workflow_step (order_id, step_order);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.order_workflow_step_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_ordering.external_order_detail (
    id BIGINT NOT NULL,
    unit_id BIGINT,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    order_id BIGINT NOT NULL REFERENCES ihms_ordering.clinical_order (order_id),
    patient_id BIGINT,
    service_id BIGINT,
    opd_ipd SMALLINT,
    opd_ipd_id BIGINT,
    specialization_id BIGINT,
    external_lab_name VARCHAR(200) NOT NULL,
    external_lab_code VARCHAR(64),
    test_name VARCHAR(200) NOT NULL,
    test_code VARCHAR(64),
    sample_type VARCHAR(64),
    instructions VARCHAR(500),
    order_date TIMESTAMP(3),
    doc_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (doc_status IN ('PENDING', 'SENT', 'RECEIVED', 'CANCELLED')),
    CONSTRAINT pk_external_order_detail PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS ix_external_order_order ON ihms_ordering.external_order_detail (order_id);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.external_order_detail_seq START WITH 1;
