-- ============================================================================
-- V5 — Walk-in visits may have no doctor schedule row.
-- Legacy EmergencyAndWalkinVisitServiceImpl.addwalkinVisitNew creates the
-- encounter for a walk-in against a doctor/department/cabin without any
-- schedule/slot. Booked appointments always carry schedule_id; walk-ins
-- resolve today's schedule when one exists and leave it NULL otherwise
-- (V1 made it NOT NULL + FK, which broke POST /appointments/walkin).
-- ============================================================================

ALTER TABLE ihms_appointment.appointment ALTER COLUMN schedule_id DROP NOT NULL;
