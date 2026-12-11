-- ============================================================================
-- V6 — Legacy bedAutoChargesJob idempotency ledger (1 daily bed charge per
-- active bedded census admission per charge_date).
-- ============================================================================
SET search_path TO ihms_adt, public;

CREATE TABLE IF NOT EXISTS ihms_adt.t_bed_auto_charge_log (
    id BIGINT NOT NULL,
    admission_id BIGINT NOT NULL REFERENCES ihms_adt.t_admission (admission_id),
    patient_id BIGINT NOT NULL,
    bed_id BIGINT NOT NULL,
    ward_id BIGINT NOT NULL,
    charge_date DATE NOT NULL,
    bed_category VARCHAR(32),
    daily_rate NUMERIC(12,2) NOT NULL DEFAULT 0,
    event_id VARCHAR(64) NOT NULL,
    charged_at TIMESTAMP(3) NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_t_bed_auto_charge_log PRIMARY KEY (id),
    CONSTRAINT uq_bed_auto_charge_adm_date UNIQUE (admission_id, charge_date)
);
CREATE INDEX IF NOT EXISTS ix_bed_auto_charge_date ON ihms_adt.t_bed_auto_charge_log (charge_date);
CREATE SEQUENCE IF NOT EXISTS ihms_adt.t_bed_auto_charge_log_seq START WITH 1;
