-- ============================================================================
-- V3 — M11 CSSD Ward Kit Indent Flow (t_cssd_indent)
-- ============================================================================
SET search_path TO ihms_cssd, public;

CREATE TABLE IF NOT EXISTS ihms_cssd.t_cssd_indent (
    indent_id BIGINT NOT NULL,
    indent_no VARCHAR(64) NOT NULL UNIQUE,
    ward_id BIGINT NOT NULL,
    kit_id BIGINT NOT NULL,
    requested_qty INTEGER NOT NULL DEFAULT 1 CHECK (requested_qty > 0),
    issued_qty INTEGER NOT NULL DEFAULT 0 CHECK (issued_qty >= 0),
    doc_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (doc_status IN ('PENDING', 'APPROVED', 'ISSUED', 'CANCELLED')),
    remarks VARCHAR(500),
    added_by BIGINT,
    added_datetime TIMESTAMP(3) DEFAULT NOW(),
    updated_datetime TIMESTAMP(3),
    CONSTRAINT pk_t_cssd_indent PRIMARY KEY (indent_id)
);
CREATE INDEX IF NOT EXISTS ix_cssd_indent_ward ON ihms_cssd.t_cssd_indent (ward_id, doc_status);
CREATE SEQUENCE IF NOT EXISTS ihms_cssd.t_cssd_indent_seq START WITH 1;
