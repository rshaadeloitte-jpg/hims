-- ============================================================================
-- V6 — M26 Worklist & Care Plan Goals / Interventions tables
-- ============================================================================
SET search_path TO ihms_nursing, public;

CREATE TABLE IF NOT EXISTS ihms_nursing.t_care_goal (
    goal_id BIGINT NOT NULL,
    care_plan_id BIGINT NOT NULL REFERENCES ihms_nursing.t_care_plan (care_plan_id),
    goal_text VARCHAR(500) NOT NULL,
    goal_status VARCHAR(24) NOT NULL DEFAULT 'IN_PROGRESS'
        CHECK (goal_status IN ('NOT_STARTED', 'IN_PROGRESS', 'ACHIEVED', 'DISCONTINUED')),
    target_date DATE,
    achieved_at TIMESTAMP(3),
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    CONSTRAINT pk_t_care_goal PRIMARY KEY (goal_id)
);
CREATE INDEX IF NOT EXISTS ix_care_goal_plan ON ihms_nursing.t_care_goal (care_plan_id);
CREATE SEQUENCE IF NOT EXISTS ihms_nursing.t_care_goal_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_nursing.t_care_intervention (
    intervention_id BIGINT NOT NULL,
    care_plan_id BIGINT NOT NULL REFERENCES ihms_nursing.t_care_plan (care_plan_id),
    intervention_text VARCHAR(500) NOT NULL,
    intervention_status VARCHAR(24) NOT NULL DEFAULT 'SCHEDULED'
        CHECK (intervention_status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'SKIPPED', 'CANCELLED')),
    scheduled_time TIMESTAMP(3),
    assigned_to BIGINT,
    completed_at TIMESTAMP(3),
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    CONSTRAINT pk_t_care_intervention PRIMARY KEY (intervention_id)
);
CREATE INDEX IF NOT EXISTS ix_care_intervention_plan ON ihms_nursing.t_care_intervention (care_plan_id);
CREATE SEQUENCE IF NOT EXISTS ihms_nursing.t_care_intervention_seq START WITH 1;
