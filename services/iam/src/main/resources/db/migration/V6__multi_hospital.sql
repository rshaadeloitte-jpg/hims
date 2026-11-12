SET search_path TO ihms_iam, public;

CREATE TABLE IF NOT EXISTS ihms_iam.t_hospital (
    id BIGSERIAL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(255) NOT NULL,
    hospital_type VARCHAR(64),
    bed_capacity INTEGER,
    registration_no VARCHAR(100),
    address_line1 VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    country VARCHAR(100),
    pincode VARCHAR(16),
    contact_no VARCHAR(32),
    email VARCHAR(255),
    lifecycle_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    onboarding_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    onboarding_step INTEGER NOT NULL DEFAULT 0,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    CONSTRAINT pk_hospital PRIMARY KEY (id),
    CONSTRAINT uq_hospital_code UNIQUE (code)
);

INSERT INTO ihms_iam.t_hospital (id, code, name, lifecycle_status, onboarding_status, onboarding_step, status, added_by, added_datetime)
VALUES (1, 'DEFAULT', 'Default Hospital', 'ACTIVE', 'COMPLETED', 0, TRUE, 1, NOW())
ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('ihms_iam.t_hospital','id'), GREATEST((SELECT MAX(id) FROM ihms_iam.t_hospital), 1000));

INSERT INTO ihms_iam.t_userrolemaster (code, description, status, added_by, added_datetime)
VALUES ('superadmin', 'Platform super administrator', TRUE, 1, NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO ihms_iam.t_userroles (user_id, role_id, added_by, added_datetime)
SELECT u.id, r.id, 1, NOW()
FROM ihms_iam.t_userdetails u
CROSS JOIN ihms_iam.t_userrolemaster r
WHERE u.username = 'superadmin' AND r.code = 'superadmin'
  AND NOT EXISTS (SELECT 1 FROM ihms_iam.t_userroles ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

UPDATE ihms_iam.t_userdetails SET unit_id = 1 WHERE unit_id IS NULL AND username <> 'superadmin';

UPDATE ihms_iam.t_userroles SET unit_id = 1 WHERE unit_id IS NULL AND user_id IN (SELECT id FROM ihms_iam.t_userdetails WHERE unit_id = 1);
