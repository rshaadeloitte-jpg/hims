-- ============================================================================
-- V3 — Doctor cabin queue linkage (appointment check-in / walk-in -> queue)
-- Legacy parity: PatientServiceHelper.saveAppointmentPatientToDoctorQueue /
-- savePatientToDoctorQueue created T_PATIENTDETAILSFORDOCTORQUEUE rows at
-- encounter creation (appointment "mark visit" + walk-in visit), keyed by
-- department and cabin/room; the doctor then pulled the next patient from
-- his cabin queue (DoctorServiceImpl.assignNextPatientToDoctor).
-- queue_token gains the same linkage: doctor_id + cabin (cabin queue),
-- appointment_id + encounter_id (one token per visit, enforced below).
-- ============================================================================

SET search_path TO ihms_queue, public;

ALTER TABLE ihms_queue.queue_token ADD COLUMN IF NOT EXISTS doctor_id BIGINT;
ALTER TABLE ihms_queue.queue_token ADD COLUMN IF NOT EXISTS appointment_id BIGINT;
ALTER TABLE ihms_queue.queue_token ADD COLUMN IF NOT EXISTS encounter_id BIGINT;
ALTER TABLE ihms_queue.queue_token ADD COLUMN IF NOT EXISTS cabin VARCHAR(50);

CREATE INDEX IF NOT EXISTS ix_queue_token_doctor_date_status
    ON ihms_queue.queue_token (doctor_id, queue_date, queue_status)
    WHERE status = TRUE;

-- One live token per encounter/appointment visit (check-in is idempotent).
CREATE UNIQUE INDEX IF NOT EXISTS ux_queue_token_encounter
    ON ihms_queue.queue_token (encounter_id) WHERE encounter_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_queue_token_appointment
    ON ihms_queue.queue_token (appointment_id) WHERE appointment_id IS NOT NULL;
