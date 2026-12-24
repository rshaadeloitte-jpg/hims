-- HIPAA technical safeguards.
-- 45 CFR 164.312(b) audit controls: who touched which record, when, from where.
-- Written by PhiAccessLogFilter in every service; read through
-- GET /api/v1/commons/audit/access. Keep at least 6 years (164.316(b)(2)).
CREATE SCHEMA IF NOT EXISTS ihms_audit;

CREATE TABLE IF NOT EXISTS ihms_audit.access_log (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    service VARCHAR(50) NOT NULL,
    username VARCHAR(100),
    user_id BIGINT,
    unit_id BIGINT,
    method VARCHAR(10) NOT NULL,
    path VARCHAR(500) NOT NULL,
    patient_id BIGINT,
    status INTEGER NOT NULL,
    remote_ip VARCHAR(64),
    correlation_id VARCHAR(128)
);
CREATE INDEX IF NOT EXISTS ix_access_log_patient ON ihms_audit.access_log (patient_id, id) WHERE patient_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_access_log_username ON ihms_audit.access_log (lower(username), id);

CREATE OR REPLACE FUNCTION ihms_audit.reject_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'ihms_audit.access_log is append-only';
END;
$$;
DROP TRIGGER IF EXISTS access_log_append_only ON ihms_audit.access_log;
CREATE TRIGGER access_log_append_only BEFORE UPDATE OR DELETE OR TRUNCATE ON ihms_audit.access_log
    FOR EACH STATEMENT EXECUTE FUNCTION ihms_audit.reject_change();

-- 164.308(a)(5)(ii)(C) log-in monitoring: lock after repeated failures.
ALTER TABLE ihms_iam.t_userdetails ADD COLUMN IF NOT EXISTS failed_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE ihms_iam.t_userdetails ADD COLUMN IF NOT EXISTS locked_until TIMESTAMPTZ;
