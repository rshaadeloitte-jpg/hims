-- ============================================================================
-- V11 — M05 Tariff Masters: tariff_master (with copay/discount rules from
-- legacy M_TARIFFCOPAYDETAILS), package_master (with class-wise rates from
-- legacy M_TARIFFPACKAGECLASSWISERATES), and health_plan_master (with
-- exclusions, age/gender eligibility, and coverage caps from M_PLANMASTER).
-- ============================================================================
SET search_path TO ihms_master, public;

CREATE TABLE IF NOT EXISTS ihms_master.tariff_master (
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
    service_id BIGINT NOT NULL,
    service_name VARCHAR(200) NOT NULL,
    service_category VARCHAR(64) NOT NULL,
    base_rate NUMERIC(14,2) NOT NULL CHECK (base_rate >= 0),
    copay_percent NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (copay_percent BETWEEN 0 AND 100),
    discount_percent NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (discount_percent BETWEEN 0 AND 100),
    is_bill_disc_applicable BOOLEAN NOT NULL DEFAULT TRUE,
    package_class VARCHAR(50),
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT pk_tariff_master PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS ix_tariff_master_service ON ihms_master.tariff_master (service_id, doc_status);
CREATE INDEX IF NOT EXISTS ix_tariff_master_category ON ihms_master.tariff_master (service_category, doc_status);
CREATE SEQUENCE IF NOT EXISTS ihms_master.tariff_master_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_master.package_master (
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
    package_code VARCHAR(64) NOT NULL,
    package_name VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    total_value NUMERIC(14,2) NOT NULL CHECK (total_value >= 0),
    sell_price NUMERIC(14,2) NOT NULL CHECK (sell_price > 0),
    services_json TEXT NOT NULL DEFAULT '[]',
    plans_json TEXT NOT NULL DEFAULT '[]',
    class_rates_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT pk_package_master PRIMARY KEY (id),
    CONSTRAINT uq_package_master_unit_code UNIQUE (unit_id, package_code)
);
CREATE INDEX IF NOT EXISTS ix_package_master_status ON ihms_master.package_master (doc_status);
CREATE SEQUENCE IF NOT EXISTS ihms_master.package_master_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_master.health_plan_master (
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
    plan_code VARCHAR(64) NOT NULL,
    plan_name VARCHAR(200) NOT NULL,
    company_id BIGINT NOT NULL,
    coverage_percent NUMERIC(5,2) NOT NULL DEFAULT 100 CHECK (coverage_percent BETWEEN 0 AND 100),
    max_coverage_amount NUMERIC(14,2) CHECK (max_coverage_amount IS NULL OR max_coverage_amount >= 0),
    exclusions_json TEXT NOT NULL DEFAULT '[]',
    is_gender_specific BOOLEAN NOT NULL DEFAULT FALSE,
    gender_id BIGINT,
    is_card_no_needed BOOLEAN NOT NULL DEFAULT FALSE,
    is_free BOOLEAN NOT NULL DEFAULT FALSE,
    is_age_required BOOLEAN NOT NULL DEFAULT FALSE,
    from_age INTEGER,
    to_age INTEGER,
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT pk_health_plan_master PRIMARY KEY (id),
    CONSTRAINT uq_health_plan_master_unit_code UNIQUE (unit_id, plan_code)
);
CREATE INDEX IF NOT EXISTS ix_health_plan_master_company ON ihms_master.health_plan_master (company_id, doc_status);
CREATE SEQUENCE IF NOT EXISTS ihms_master.health_plan_master_seq START WITH 1;
