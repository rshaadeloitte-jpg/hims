-- ============================================================================
-- V7 — M14 Procurement Indent Invoice (t_indent_invoice)
-- ============================================================================
SET search_path TO ihms_item, public;

CREATE TABLE IF NOT EXISTS ihms_item.t_indent_invoice (
    invoice_id BIGINT NOT NULL,
    indent_id BIGINT NOT NULL,
    invoice_no VARCHAR(64) NOT NULL UNIQUE,
    supplier_id BIGINT,
    store_id BIGINT NOT NULL,
    invoice_date DATE NOT NULL DEFAULT CURRENT_DATE,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
    net_amount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (net_amount >= 0),
    doc_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (doc_status IN ('DRAFT', 'POSTED', 'PAID', 'CANCELLED')),
    remarks VARCHAR(500),
    added_by BIGINT,
    added_datetime TIMESTAMP(3) DEFAULT NOW(),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    CONSTRAINT pk_t_indent_invoice PRIMARY KEY (invoice_id)
);
CREATE INDEX IF NOT EXISTS ix_indent_invoice_indent ON ihms_item.t_indent_invoice (indent_id);
CREATE SEQUENCE IF NOT EXISTS ihms_item.t_indent_invoice_seq START WITH 1;
