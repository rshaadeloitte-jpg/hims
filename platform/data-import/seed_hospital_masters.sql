-- ============================================================================
-- iHMS Comprehensive Hospital Master Data Seed Script
-- Target DB: PostgreSQL (hims) — idempotent (safe to re-run)
--
-- Covers 22 operational hospital master domains modeled on a multi-unit
-- Rajasthan Tertiary Care Hospital network (SMS Medical College & Hospital,
-- Jaipuria Hospital, Mahila Chikitsalaya — Jaipur, Rajasthan).
-- Preserves existing LGD/Geo/ICD-11 reference tables untouched.
-- ============================================================================

BEGIN;

-- ============================================================================
-- 1. HOSPITALS / UNITS / SUBUNITS / LOCATIONS / CITIES (ihms_master)
-- ============================================================================

-- Upgrade existing ID=1 placeholder unit to real primary hospital & add 2 sister units
INSERT INTO ihms_master."M_UNITMASTER" (
    "ID", "UnitID", "STATUS", "ADDEDBY", "ADDEDDATETIME", "UPDATEDDATETIME", "SYNCHRONIZED",
    "CODE", "NAME", "DESCRIPTION", "ADDRESSLINE1", "CITY", "DISTRICT", "STATE", "COUNTRY", "PINCODE",
    "CONTACTNO", "EMAIL", "UNITPREFIXFORMRNO", "DISTRICTID", "BEDCAPACITY", "ISOPERATIONAL",
    "ISPARENT", "ISALLOWONLINE", "ALLOWDIRECTONLINEAPPOINTMENT", "ENABLEEHR", "ENABLEOTPBASEDLOGIN",
    "ENABLEWHATSAPP", "ISEAUSHADHIDATASYNC", "ABDMHFRID", "ABDMFACILITYNAME", "NINCODE",
    "EAUSHADHISTOREID", "ERAKTKOSHUNITID", "PHARMACYLICENSENO", "CLINICREGNO"
) VALUES
    (1, 1, TRUE, 1, NOW(), NOW(), FALSE,
     'SMS-JAI', 'SMS Medical College & Attached Hospital', 'Tertiary Care Teaching Hospital, Jaipur',
     'Jawahar Lal Nehru Marg, Gangawal Park', 'Jaipur', 'Jaipur', 'Rajasthan', 'India', '302004',
     '0141-2518380', 'ms.smshospital@rajasthan.gov.in', 'SMS', 571, 2400, TRUE,
     TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE,
     'IN0810000123', 'SMS Medical College & Attached Hospital Jaipur', '3285614901',
     'RMSCL-JAI-001', 'RJ-JAI-001', 'RJ-JAI-DL-2026-001', 'CEA-RJ-JAI-0001'),
    (2, 2, TRUE, 1, NOW(), NOW(), FALSE,
     'JAI-GOV', 'RUHS Jaipuria Government Hospital', 'Multi-Specialty Government District Hospital, Jaipur',
     'JLN Marg, Malviya Nagar', 'Jaipur', 'Jaipur', 'Rajasthan', 'India', '302018',
     '0141-2551500', 'ms.jaipuria@rajasthan.gov.in', 'JPH', 571, 650, TRUE,
     FALSE, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE,
     'IN0810000124', 'RUHS Jaipuria Government Hospital Jaipur', '3285614902',
     'RMSCL-JAI-002', 'RJ-JAI-002', 'RJ-JAI-DL-2026-002', 'CEA-RJ-JAI-0002'),
    (3, 3, TRUE, 1, NOW(), NOW(), FALSE,
     'MCH-JAI', 'Mahila Chikitsalaya Sanganeri Gate', 'Maternity, Obstetrics & Neonatal Care Hospital, Jaipur',
     'Sanganeri Gate, Agra Road', 'Jaipur', 'Jaipur', 'Rajasthan', 'India', '302003',
     '0141-2603214', 'ms.mahila@rajasthan.gov.in', 'MCH', 571, 500, TRUE,
     FALSE, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE,
     'IN0810000125', 'Mahila Chikitsalaya Sanganeri Gate Jaipur', '3285614903',
     'RMSCL-JAI-003', 'RJ-JAI-003', 'RJ-JAI-DL-2026-003', 'CEA-RJ-JAI-0003')
ON CONFLICT ("ID") DO UPDATE SET
    "CODE" = EXCLUDED."CODE",
    "NAME" = EXCLUDED."NAME",
    "DESCRIPTION" = EXCLUDED."DESCRIPTION",
    "ADDRESSLINE1" = EXCLUDED."ADDRESSLINE1",
    "CITY" = EXCLUDED."CITY",
    "DISTRICT" = EXCLUDED."DISTRICT",
    "STATE" = EXCLUDED."STATE",
    "COUNTRY" = EXCLUDED."COUNTRY",
    "PINCODE" = EXCLUDED."PINCODE",
    "CONTACTNO" = EXCLUDED."CONTACTNO",
    "EMAIL" = EXCLUDED."EMAIL",
    "UNITPREFIXFORMRNO" = EXCLUDED."UNITPREFIXFORMRNO",
    "DISTRICTID" = EXCLUDED."DISTRICTID",
    "BEDCAPACITY" = EXCLUDED."BEDCAPACITY",
    "ISOPERATIONAL" = EXCLUDED."ISOPERATIONAL",
    "ENABLEEHR" = EXCLUDED."ENABLEEHR",
    "ENABLEWHATSAPP" = EXCLUDED."ENABLEWHATSAPP",
    "ABDMHFRID" = EXCLUDED."ABDMHFRID",
    "ABDMFACILITYNAME" = EXCLUDED."ABDMFACILITYNAME",
    "NINCODE" = EXCLUDED."NINCODE",
    "EAUSHADHISTOREID" = EXCLUDED."EAUSHADHISTOREID",
    "ERAKTKOSHUNITID" = EXCLUDED."ERAKTKOSHUNITID",
    "UPDATEDDATETIME" = NOW();

INSERT INTO ihms_master.unit (
    id, unit_code, name, description, is_parent, is_operational, is_central_store, bed_capacity,
    address_line1, district_id, pincode, contact_no, email, unit_prefix_for_mrn,
    abdm_hfr_id, nin_code, eaushadhi_store_id, eraktkosh_unit_id, pharmacy_license_no, clinic_reg_no,
    unit_id, status, added_by, added_datetime, updated_datetime
) VALUES
    (1, 'SMS-JAI', 'SMS Medical College & Attached Hospital', 'Tertiary Care Teaching Hospital, Jaipur',
     TRUE, TRUE, TRUE, 2400, 'Jawahar Lal Nehru Marg, Gangawal Park, Jaipur', 571, '302004',
     '0141-2518380', 'ms.smshospital@rajasthan.gov.in', 'SMS',
     'IN0810000123', '3285614901', 'RMSCL-JAI-001', 'RJ-JAI-001', 'RJ-JAI-DL-2026-001', 'CEA-RJ-JAI-0001',
     1, TRUE, 1, NOW(), NOW()),
    (2, 'JAI-GOV', 'RUHS Jaipuria Government Hospital', 'Multi-Specialty District Hospital, Jaipur',
     FALSE, TRUE, FALSE, 650, 'JLN Marg, Malviya Nagar, Jaipur', 571, '302018',
     '0141-2551500', 'ms.jaipuria@rajasthan.gov.in', 'JPH',
     'IN0810000124', '3285614902', 'RMSCL-JAI-002', 'RJ-JAI-002', 'RJ-JAI-DL-2026-002', 'CEA-RJ-JAI-0002',
     2, TRUE, 1, NOW(), NOW()),
    (3, 'MCH-JAI', 'Mahila Chikitsalaya Sanganeri Gate', 'Maternity, Obstetrics & Neonatal Hospital, Jaipur',
     FALSE, TRUE, FALSE, 500, 'Sanganeri Gate, Agra Road, Jaipur', 571, '302003',
     '0141-2603214', 'ms.mahila@rajasthan.gov.in', 'MCH',
     'IN0810000125', '3285614903', 'RMSCL-JAI-003', 'RJ-JAI-003', 'RJ-JAI-DL-2026-003', 'CEA-RJ-JAI-0003',
     3, TRUE, 1, NOW(), NOW())
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    bed_capacity = EXCLUDED.bed_capacity,
    updated_datetime = NOW();

INSERT INTO ihms_master.unit_config (
    id, unit_id, is_med_verify, is_auto_indent, auto_indent_execution_time,
    allow_direct_online_appointment, allow_lab_normal_result_review, enable_ehr,
    enable_otp_based_login, enable_whatsapp, is_eaushadhi_data_sync,
    status, added_by, added_datetime
) VALUES
    (1, 1, TRUE, TRUE, '06:00', TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, 1, NOW()),
    (2, 2, TRUE, TRUE, '06:30', TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, 1, NOW()),
    (3, 3, TRUE, TRUE, '07:00', TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, TRUE, 1, NOW())
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_master.subunit (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'OPD-BLK', 'Dhanwantari OPD Block'),
    (2, 1, TRUE, 1, NOW(), 'IPD-BLK', 'Charak Main IPD Block'),
    (3, 1, TRUE, 1, NOW(), 'TRM-CTR', 'Trauma & Emergency Centre'),
    (4, 1, TRUE, 1, NOW(), 'SS-BLK',  'Super-Specialty Block (Cardio/Neuro/Nephro)'),
    (5, 1, TRUE, 1, NOW(), 'DIAG-WG', 'Central Diagnostics & Imaging Wing'),
    (6, 1, TRUE, 1, NOW(), 'MCH-WG',  'Mother & Child Health Wing')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_master.facility_location (id, unit_id, location_type, code, name, parent_id, sequence_no, token_prefix, status, added_by, added_datetime) VALUES
    (1,  1, 'BUILDING', 'BLD-OPD', 'Dhanwantari OPD Tower', NULL, 1, 'OPD', TRUE, 1, NOW()),
    (2,  1, 'BUILDING', 'BLD-IPD', 'Charak Main IPD Block', NULL, 2, 'IPD', TRUE, 1, NOW()),
    (3,  1, 'BUILDING', 'BLD-TRM', 'Trauma & Emergency Block', NULL, 3, 'EMG', TRUE, 1, NOW()),
    (4,  1, 'FLOOR',    'OPD-GF',  'OPD Ground Floor (Reg/Pharmacy/Medicine)', 1, 1, 'GF', TRUE, 1, NOW()),
    (5,  1, 'FLOOR',    'OPD-1F',  'OPD First Floor (Surgery/Ortho/ENT/Eye)', 1, 2, '1F', TRUE, 1, NOW()),
    (6,  1, 'FLOOR',    'OPD-2F',  'OPD Second Floor (Paeds/OBGYN/Cardio)', 1, 3, '2F', TRUE, 1, NOW()),
    (7,  1, 'ROOM',     'OPD-101', 'Medicine Consultation Room 1', 4, 1, 'MED', TRUE, 1, NOW()),
    (8,  1, 'ROOM',     'OPD-102', 'Medicine Consultation Room 2', 4, 2, 'MED', TRUE, 1, NOW()),
    (9,  1, 'ROOM',     'OPD-201', 'Surgery Consultation Room 1', 5, 1, 'SUR', TRUE, 1, NOW()),
    (10, 1, 'ROOM',     'OPD-202', 'Orthopaedics Consultation Room 1', 5, 2, 'ORT', TRUE, 1, NOW()),
    (11, 1, 'ROOM',     'OPD-301', 'Paediatrics Consultation Room 1', 6, 1, 'PED', TRUE, 1, NOW()),
    (12, 1, 'ROOM',     'OPD-302', 'OBGYN Consultation Room 1', 6, 2, 'OBG', TRUE, 1, NOW())
ON CONFLICT (id) DO NOTHING;

-- Rajasthan major cities (state_id = 28 Rajasthan, district_id = 571 Jaipur)
INSERT INTO ihms_master.geo_city (id, unit_id, status, added_by, added_datetime, district_id, state_id, code, name) VALUES
    (1, 1, TRUE, 1, NOW(), 571, 28, 'JAI', 'Jaipur'),
    (2, 1, TRUE, 1, NOW(), NULL, 28, 'JDH', 'Jodhpur'),
    (3, 1, TRUE, 1, NOW(), NULL, 28, 'UDR', 'Udaipur'),
    (4, 1, TRUE, 1, NOW(), NULL, 28, 'KOT', 'Kota'),
    (5, 1, TRUE, 1, NOW(), NULL, 28, 'AJM', 'Ajmer'),
    (6, 1, TRUE, 1, NOW(), NULL, 28, 'BKN', 'Bikaner'),
    (7, 1, TRUE, 1, NOW(), NULL, 28, 'ALW', 'Alwar'),
    (8, 1, TRUE, 1, NOW(), NULL, 28, 'BHL', 'Bhilwara'),
    (9, 1, TRUE, 1, NOW(), NULL, 28, 'SKR', 'Sikar'),
    (10, 1, TRUE, 1, NOW(), NULL, 28, 'PAL', 'Pali')
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 2. DEPARTMENTS & SPECIALIZATIONS (ihms_master)
-- ============================================================================

-- Clean up the 20 seeded TEST DATA labels and add 5 additional tertiary departments
INSERT INTO ihms_master."M_DEPARTMENTMASTER" (
    "ID", "UnitID", "STATUS", "ADDEDBY", "ADDEDDATETIME", "UPDATEDDATETIME", "SYNCHRONIZED",
    "CODE", "DESCRIPTION", "ISCLINICAL", "ISPAEDIATRICSDEPARTMENT", "FEMALEDEPARTMENT",
    "TIMESLOT", "NOOFPATIENT", "TOKENPREFIX", "ISIPD", "ISEMERGENCY", "ISTELECONSULT", "ONLINEAPPOINTMENTCOUNT"
) VALUES
    (1,  1, TRUE, 1, NOW(), NOW(), FALSE, 'MED',  'General Medicine',            TRUE,  FALSE, FALSE, 15, 80,  'MED', TRUE,  FALSE, TRUE,  40),
    (2,  1, TRUE, 1, NOW(), NOW(), FALSE, 'SUR',  'General Surgery',             TRUE,  FALSE, FALSE, 15, 70,  'SUR', TRUE,  FALSE, TRUE,  35),
    (3,  1, TRUE, 1, NOW(), NOW(), FALSE, 'PED',  'Paediatrics',                 TRUE,  TRUE,  FALSE, 15, 80,  'PED', TRUE,  FALSE, TRUE,  40),
    (4,  1, TRUE, 1, NOW(), NOW(), FALSE, 'OBG',  'Obstetrics & Gynaecology',    TRUE,  FALSE, TRUE,  15, 80,  'OBG', TRUE,  FALSE, TRUE,  40),
    (5,  1, TRUE, 1, NOW(), NOW(), FALSE, 'ORT',  'Orthopaedics',                TRUE,  FALSE, FALSE, 15, 65,  'ORT', TRUE,  FALSE, TRUE,  30),
    (6,  1, TRUE, 1, NOW(), NOW(), FALSE, 'ENT',  'ENT (Otorhinolaryngology)',   TRUE,  FALSE, FALSE, 15, 60,  'ENT', TRUE,  FALSE, TRUE,  30),
    (7,  1, TRUE, 1, NOW(), NOW(), FALSE, 'OPH',  'Ophthalmology',               TRUE,  FALSE, FALSE, 15, 70,  'OPH', TRUE,  FALSE, TRUE,  35),
    (8,  1, TRUE, 1, NOW(), NOW(), FALSE, 'DERM', 'Dermatology',                 TRUE,  FALSE, FALSE, 15, 60,  'DRM', FALSE, FALSE, TRUE,  30),
    (9,  1, TRUE, 1, NOW(), NOW(), FALSE, 'PSY',  'Psychiatry',                  TRUE,  FALSE, FALSE, 20, 45,  'PSY', TRUE,  FALSE, TRUE,  20),
    (10, 1, TRUE, 1, NOW(), NOW(), FALSE, 'CARD', 'Cardiology',                  TRUE,  FALSE, FALSE, 15, 60,  'CRD', TRUE,  FALSE, TRUE,  30),
    (11, 1, TRUE, 1, NOW(), NOW(), FALSE, 'NEPH', 'Nephrology',                  TRUE,  FALSE, FALSE, 15, 50,  'NEP', TRUE,  FALSE, TRUE,  25),
    (12, 1, TRUE, 1, NOW(), NOW(), FALSE, 'NEUR', 'Neurology',                   TRUE,  FALSE, FALSE, 15, 55,  'NEU', TRUE,  FALSE, TRUE,  25),
    (13, 1, TRUE, 1, NOW(), NOW(), FALSE, 'EMRG', 'Emergency & Trauma',          TRUE,  FALSE, FALSE, 10, 150, 'EMG', TRUE,  TRUE,  FALSE, 0),
    (14, 1, TRUE, 1, NOW(), NOW(), FALSE, 'ANES', 'Anaesthesiology & Critical Care', FALSE, FALSE, FALSE, 15, 30, 'ANE', TRUE, FALSE, FALSE, 0),
    (15, 1, TRUE, 1, NOW(), NOW(), FALSE, 'RAD',  'Radiodiagnosis & Imaging',    FALSE, FALSE, FALSE, 15, 120, 'RAD', FALSE, FALSE, FALSE, 60),
    (16, 1, TRUE, 1, NOW(), NOW(), FALSE, 'PATH', 'Pathology & Central Lab',     FALSE, FALSE, FALSE, 10, 200, 'LAB', FALSE, FALSE, FALSE, 100),
    (17, 1, TRUE, 1, NOW(), NOW(), FALSE, 'BB',   'Blood Bank & Transfusion',    FALSE, FALSE, FALSE, 15, 60,  'BLD', FALSE, FALSE, FALSE, 0),
    (18, 1, TRUE, 1, NOW(), NOW(), FALSE, 'PHAR', 'Pharmacy & Drug Store',       FALSE, FALSE, FALSE, 10, 250, 'PHR', FALSE, FALSE, FALSE, 0),
    (19, 1, TRUE, 1, NOW(), NOW(), FALSE, 'PHYS', 'Physiotherapy & Rehab',       FALSE, FALSE, FALSE, 20, 50,  'PHY', FALSE, FALSE, FALSE, 25),
    (20, 1, TRUE, 1, NOW(), NOW(), FALSE, 'DENT', 'Dental Surgery',              TRUE,  FALSE, FALSE, 15, 60,  'DNT', FALSE, FALSE, TRUE,  30),
    (21, 1, TRUE, 1, NOW(), NOW(), FALSE, 'ONCO', 'Medical & Surgical Oncology', TRUE,  FALSE, FALSE, 20, 45,  'ONC', TRUE,  FALSE, TRUE,  20),
    (22, 1, TRUE, 1, NOW(), NOW(), FALSE, 'URO',  'Urology',                     TRUE,  FALSE, FALSE, 15, 50,  'URO', TRUE,  FALSE, TRUE,  25),
    (23, 1, TRUE, 1, NOW(), NOW(), FALSE, 'GAST', 'Gastroenterology',            TRUE,  FALSE, FALSE, 15, 50,  'GAS', TRUE,  FALSE, TRUE,  25),
    (24, 1, TRUE, 1, NOW(), NOW(), FALSE, 'PULM', 'Pulmonary Medicine (TB & Chest)', TRUE, FALSE, FALSE, 15, 60, 'PLM', TRUE, FALSE, TRUE, 30),
    (25, 1, TRUE, 1, NOW(), NOW(), FALSE, 'NEON', 'Neonatology (NICU)',          TRUE,  TRUE,  FALSE, 15, 40,  'NEO', TRUE,  FALSE, FALSE, 15)
ON CONFLICT ("ID") DO UPDATE SET
    "CODE" = EXCLUDED."CODE",
    "DESCRIPTION" = EXCLUDED."DESCRIPTION",
    "ISCLINICAL" = EXCLUDED."ISCLINICAL",
    "ISPAEDIATRICSDEPARTMENT" = EXCLUDED."ISPAEDIATRICSDEPARTMENT",
    "FEMALEDEPARTMENT" = EXCLUDED."FEMALEDEPARTMENT",
    "TOKENPREFIX" = EXCLUDED."TOKENPREFIX",
    "ISIPD" = EXCLUDED."ISIPD",
    "ISEMERGENCY" = EXCLUDED."ISEMERGENCY",
    "ISTELECONSULT" = EXCLUDED."ISTELECONSULT",
    "ONLINEAPPOINTMENTCOUNT" = EXCLUDED."ONLINEAPPOINTMENTCOUNT",
    "UPDATEDDATETIME" = NOW();

INSERT INTO ihms_master.specialization (id, unit_id, status, added_by, added_datetime, updated_datetime, code, description, print_order) VALUES
    (1,  1, TRUE, 1, NOW(), NOW(), 'MED',  'General Medicine', 1),
    (2,  1, TRUE, 1, NOW(), NOW(), 'SUR',  'General Surgery', 2),
    (3,  1, TRUE, 1, NOW(), NOW(), 'PED',  'Paediatrics', 3),
    (4,  1, TRUE, 1, NOW(), NOW(), 'OBG',  'Obstetrics & Gynaecology', 4),
    (5,  1, TRUE, 1, NOW(), NOW(), 'ORT',  'Orthopaedics', 5),
    (6,  1, TRUE, 1, NOW(), NOW(), 'ENT',  'ENT', 6),
    (7,  1, TRUE, 1, NOW(), NOW(), 'OPH',  'Ophthalmology', 7),
    (8,  1, TRUE, 1, NOW(), NOW(), 'DERM', 'Dermatology', 8),
    (9,  1, TRUE, 1, NOW(), NOW(), 'PSY',  'Psychiatry', 9),
    (10, 1, TRUE, 1, NOW(), NOW(), 'CARD', 'Cardiology', 10),
    (11, 1, TRUE, 1, NOW(), NOW(), 'NEPH', 'Nephrology', 11),
    (12, 1, TRUE, 1, NOW(), NOW(), 'NEUR', 'Neurology', 12),
    (13, 1, TRUE, 1, NOW(), NOW(), 'EMRG', 'Emergency Medicine', 13),
    (14, 1, TRUE, 1, NOW(), NOW(), 'ANES', 'Anaesthesiology', 14),
    (15, 1, TRUE, 1, NOW(), NOW(), 'RAD',  'Radiology', 15),
    (16, 1, TRUE, 1, NOW(), NOW(), 'PATH', 'Pathology', 16),
    (17, 1, TRUE, 1, NOW(), NOW(), 'BB',   'Transfusion Medicine', 17),
    (18, 1, TRUE, 1, NOW(), NOW(), 'PHAR', 'Clinical Pharmacology', 18),
    (19, 1, TRUE, 1, NOW(), NOW(), 'PHYS', 'Physiotherapy', 19),
    (20, 1, TRUE, 1, NOW(), NOW(), 'DENT', 'Dental Surgery', 20),
    (21, 1, TRUE, 1, NOW(), NOW(), 'ONCO', 'Oncology', 21),
    (22, 1, TRUE, 1, NOW(), NOW(), 'URO',  'Urology', 22),
    (23, 1, TRUE, 1, NOW(), NOW(), 'GAST', 'Gastroenterology', 23),
    (24, 1, TRUE, 1, NOW(), NOW(), 'PULM', 'Pulmonary Medicine', 24),
    (25, 1, TRUE, 1, NOW(), NOW(), 'NEON', 'Neonatology', 25)
ON CONFLICT (id) DO UPDATE SET
    code = EXCLUDED.code,
    description = EXCLUDED.description,
    print_order = EXCLUDED.print_order,
    updated_datetime = NOW();

-- ============================================================================
-- 3. DOCTORS, DOCTOR TYPES, MAPPINGS & SCHEDULES (ihms_master & ihms_appointment)
-- ============================================================================

INSERT INTO ihms_master.doctor_type (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'PROF',  'Professor & Head of Department'),
    (2, 1, TRUE, 1, NOW(), 'CONS',  'Senior Consultant'),
    (3, 1, TRUE, 1, NOW(), 'ASSOC', 'Associate Professor'),
    (4, 1, TRUE, 1, NOW(), 'SR',    'Senior Resident'),
    (5, 1, TRUE, 1, NOW(), 'JR',    'Junior Resident'),
    (6, 1, TRUE, 1, NOW(), 'MO',    'Medical Officer')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_master.doctor (
    id, first_name, last_name, mobile_no, email_id, employee_number, registration_number, doctor_no,
    education, experience, specialization_id, doctor_type_id, is_hod, is_concession_authority,
    unit_id, status, added_by, added_datetime, updated_datetime
) VALUES
    (1,  'Arvind',   'Sharma',     '9829011001', 'arvind.sharma@smshospital.in',   'EMP-1001', 'RMC-2008-11201', 'DOC-001', 'MD (General Medicine)',        '18 yrs', 1,  1, TRUE,  TRUE,  1, TRUE, 1, NOW(), NOW()),
    (2,  'Rajendra', 'Rathore',    '9829011002', 'rajendra.rathore@smshospital.in','EMP-1002', 'RMC-2007-10845', 'DOC-002', 'MS (General Surgery)',         '19 yrs', 2,  1, TRUE,  TRUE,  1, TRUE, 1, NOW(), NOW()),
    (3,  'Kavita',   'Agarwal',    '9829011003', 'kavita.agarwal@smshospital.in',  'EMP-1003', 'RMC-2010-14521', 'DOC-003', 'MD (Paediatrics)',             '15 yrs', 3,  1, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (4,  'Sunita',   'Meena',      '9829011004', 'sunita.meena@smshospital.in',    'EMP-1004', 'RMC-2009-13290', 'DOC-004', 'MS (Obstetrics & Gynaecology)','16 yrs', 4,  1, TRUE,  TRUE,  1, TRUE, 1, NOW(), NOW()),
    (5,  'Vikram',   'Shekhawat',  '9829011005', 'vikram.shekhawat@smshospital.in','EMP-1005', 'RMC-2011-16230', 'DOC-005', 'MS (Orthopaedics)',            '14 yrs', 5,  1, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (6,  'Deepak',   'Joshi',      '9829011006', 'deepak.joshi@smshospital.in',    'EMP-1006', 'RMC-2012-17801', 'DOC-006', 'MS (ENT)',                     '13 yrs', 6,  2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (7,  'Priya',    'Khandelwal', '9829011007', 'priya.k@smshospital.in',         'EMP-1007', 'RMC-2013-19012', 'DOC-007', 'MS (Ophthalmology)',           '12 yrs', 7,  2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (8,  'Neha',     'Choudhary',  '9829011008', 'neha.c@smshospital.in',          'EMP-1008', 'RMC-2015-21400', 'DOC-008', 'MD (Dermatology)',             '10 yrs', 8,  2, FALSE, FALSE, 1, TRUE, 1, NOW(), NOW()),
    (9,  'Manish',   'Garg',       '9829011009', 'manish.garg@smshospital.in',     'EMP-1009', 'RMC-2014-20118', 'DOC-009', 'MD (Psychiatry)',              '11 yrs', 9,  2, FALSE, FALSE, 1, TRUE, 1, NOW(), NOW()),
    (10, 'Suresh',   'Bhati',      '9829011010', 'suresh.bhati@smshospital.in',    'EMP-1010', 'RMC-2006-09821', 'DOC-010', 'DM (Cardiology)',              '20 yrs', 10, 1, TRUE,  TRUE,  1, TRUE, 1, NOW(), NOW()),
    (11, 'Alok',     'Mathur',     '9829011011', 'alok.mathur@smshospital.in',     'EMP-1011', 'RMC-2010-14992', 'DOC-011', 'DM (Nephrology)',              '15 yrs', 11, 2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (12, 'Ritu',     'Bhardwaj',   '9829011012', 'ritu.bhardwaj@smshospital.in',   'EMP-1012', 'RMC-2011-16455', 'DOC-012', 'DM (Neurology)',               '14 yrs', 12, 2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (13, 'Harish',   'Chauhan',    '9829011013', 'harish.chauhan@smshospital.in',  'EMP-1013', 'RMC-2016-23110', 'DOC-013', 'MD (Emergency Medicine)',      '9 yrs',  13, 2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (14, 'Sanjay',   'Purohit',    '9829011014', 'sanjay.purohit@smshospital.in',  'EMP-1014', 'RMC-2009-13904', 'DOC-014', 'MD (Anaesthesiology)',         '16 yrs', 14, 1, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (15, 'Anjali',   'Verma',      '9829011015', 'anjali.verma@smshospital.in',    'EMP-1015', 'RMC-2012-18220', 'DOC-015', 'MD (Radiodiagnosis)',          '13 yrs', 15, 2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (16, 'Prakash',  'Jain',       '9829011016', 'prakash.jain@smshospital.in',    'EMP-1016', 'RMC-2008-12008', 'DOC-016', 'MD (Pathology)',               '17 yrs', 16, 1, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (17, 'Meenakshi','Pareek',     '9829011017', 'meenakshi.p@smshospital.in',     'EMP-1017', 'RDC-2014-05120', 'DOC-017', 'MDS (Oral Surgery)',           '11 yrs', 20, 2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (18, 'Ashok',    'Kothari',    '9829011018', 'ashok.kothari@smshospital.in',   'EMP-1018', 'RMC-2007-10550', 'DOC-018', 'DM (Medical Oncology)',        '18 yrs', 21, 1, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (19, 'Pankaj',   'Saini',      '9829011019', 'pankaj.saini@smshospital.in',    'EMP-1019', 'RMC-2013-19510', 'DOC-019', 'MCh (Urology)',                '12 yrs', 22, 2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW()),
    (20, 'Swati',    'Kulkarni',   '9829011020', 'swati.k@smshospital.in',         'EMP-1020', 'RMC-2015-22014', 'DOC-020', 'MD (Pulmonary Medicine)',      '10 yrs', 24, 2, TRUE,  FALSE, 1, TRUE, 1, NOW(), NOW())
ON CONFLICT (id) DO UPDATE SET
    first_name = EXCLUDED.first_name,
    last_name = EXCLUDED.last_name,
    mobile_no = EXCLUDED.mobile_no,
    email_id = EXCLUDED.email_id,
    registration_number = EXCLUDED.registration_number,
    doctor_no = EXCLUDED.doctor_no,
    education = EXCLUDED.education,
    experience = EXCLUDED.experience,
    specialization_id = EXCLUDED.specialization_id,
    doctor_type_id = EXCLUDED.doctor_type_id,
    is_hod = EXCLUDED.is_hod,
    updated_datetime = NOW();

INSERT INTO ihms_master.doctor_department (id, unit_id, doctor_id, department_id, is_default_doctor, max_patients_per_day, is_unit_head, status, added_by, added_datetime)
SELECT d.id, 1, d.id, d.specialization_id, TRUE, 60, d.is_hod, TRUE, 1, NOW()
FROM ihms_master.doctor d WHERE d.id BETWEEN 1 AND 20
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_master.doctor_unit (id, unit_id, doctor_id, status, added_by, added_datetime)
SELECT d.id, 1, d.id, TRUE, 1, NOW()
FROM ihms_master.doctor d WHERE d.id BETWEEN 1 AND 20
ON CONFLICT (id) DO NOTHING;

-- Mon-Sat morning OPD schedules (day_of_week 1..6) for clinical doctors 1..13, 17..20
INSERT INTO ihms_appointment.doctor_schedule (
    id, unit_id, status, added_by, added_datetime, doctor_id, day_of_week, start_time, end_time, slot_minutes, department_id, cabin
)
SELECT
    100 + (d.id * 10) + dow.d,
    1, TRUE, 1, NOW(),
    d.id, dow.d::smallint, TIME '09:00', TIME '14:00', 15, d.specialization_id, 'OPD-' || (100 + d.id)
FROM ihms_master.doctor d
CROSS JOIN (VALUES (1),(2),(3),(4),(5),(6)) AS dow(d)
WHERE d.id IN (1,2,3,4,5,6,7,8,9,10,11,12,13,17,18,19,20)
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 4. PAYERS / SPONSORS / CONCESSIONS / TARIFFS / PACKAGES / HEALTH PLANS
-- ============================================================================

INSERT INTO ihms_master."M_COMPANYMASTER" (
    "ID", "UnitID", "STATUS", "ADDEDBY", "ADDEDDATETIME", "SYNCHRONIZED",
    "CODE", "DESCRIPTION", "TOTALLIMIT", "CREDITLIMIT", "MOUDISPER", "FLATPER",
    "CONTACTPERSON", "EMAIL", "CREDIT_ALLOWED", "ADDRESS", "PINCODE"
) VALUES
    (1, 1, TRUE, 1, NOW(), FALSE, 'CHIRANJEEVI', 'Mukhyamantri Chiranjeevi / MAA Swasthya Bima Yojana', 2500000.00, 2500000, 0, 0, 'RSHAA State Nodal Officer', 'nodal.rshaa@rajasthan.gov.in', TRUE, 'Swasthya Bhawan, Tilak Marg, Jaipur', '302005'),
    (2, 1, TRUE, 1, NOW(), FALSE, 'RGHS',        'Rajasthan Government Health Scheme (RGHS)',              1000000.00, 1000000, 0, 0, 'RGHS Project Director',     'rghs.helpdesk@rajasthan.gov.in', TRUE, 'Vitta Bhawan, Janpath, Jaipur', '302005'),
    (3, 1, TRUE, 1, NOW(), FALSE, 'PMJAY',       'Ayushman Bharat PM-JAY (NHA)',                           500000.00,  500000,  0, 0, 'State Health Agency',       'sha.pmjay@rajasthan.gov.in', TRUE, 'Swasthya Bhawan, Jaipur', '302005'),
    (4, 1, TRUE, 1, NOW(), FALSE, 'CGHS',        'Central Government Health Scheme (CGHS)',                1000000.00, 1000000, 10, 0, 'Additional Director CGHS', 'ad.cghs.jaipur@nic.in', TRUE, 'Kendriya Sadan, Vidyadhar Nagar, Jaipur', '302039'),
    (5, 1, TRUE, 1, NOW(), FALSE, 'ESIC',        'Employees State Insurance Corporation (ESIC)',           500000.00,  500000,  10, 0, 'ESIC Regional Director',   'rd-rajasthan@esic.nic.in', TRUE, 'Panchdeep Bhawan, Bhawani Singh Rd, Jaipur', '302001'),
    (6, 1, TRUE, 1, NOW(), FALSE, 'ECHS',        'Ex-Servicemen Contributory Health Scheme (ECHS)',        1000000.00, 1000000, 10, 0, 'OIC ECHS Polyclinic',      'echs.jaipur@gov.in', TRUE, 'Military Station, Jaipur', '302012'),
    (7, 1, TRUE, 1, NOW(), FALSE, 'STAR-TPA',    'Star Health & Allied Insurance TPA',                     1500000.00, 1500000, 5, 0,  'Claims Manager Jaipur',    'claims.jaipur@starhealth.in', TRUE, 'MI Road, Jaipur', '302001'),
    (8, 1, TRUE, 1, NOW(), FALSE, 'ICICI-TPA',   'ICICI Lombard Health Insurance TPA',                     1500000.00, 1500000, 5, 0,  'Health Desk Manager',      'healthclaims@icicilombard.com', TRUE, 'C-Scheme, Jaipur', '302001')
ON CONFLICT ("ID") DO NOTHING;

INSERT INTO ihms_master.concession_template (id, unit_id, status, added_by, added_datetime, code, name, scheme, description, max_percent_off, requires_approval, doc_status) VALUES
    (1, 1, TRUE, 1, NOW(), 'CONC-BPL',   'BPL / Antyodaya Free Care',     'BPL',         '100% waiver for verified BPL cardholders',           100.00, FALSE, 1),
    (2, 1, TRUE, 1, NOW(), 'CONC-CHIR',  'Chiranjeevi Cashless Waiver',   'CHIRANJEEVI', '100% cashless package under MAA/Chiranjeevi Yojana', 100.00, FALSE, 1),
    (3, 1, TRUE, 1, NOW(), 'CONC-SNR',   'Senior Citizen Concession',     'SENIOR',      '50% discount on diagnostics & OPD for age 60+',      50.00,  FALSE, 1),
    (4, 1, TRUE, 1, NOW(), 'CONC-STAFF', 'Hospital Employee Concession',  'STAFF',       '75% concession for hospital staff & dependents',     75.00,  TRUE,  1),
    (5, 1, TRUE, 1, NOW(), 'CONC-FF',    'Freedom Fighter / War Widow',   'GOVT',        '100% waiver for freedom fighters and war widows',    100.00, FALSE, 1),
    (6, 1, TRUE, 1, NOW(), 'CONC-POOR',  'Indigent Patient Welfare Fund', 'RMRS',        'Up to 100% waiver approved by Medical Superintendent', 100.00, TRUE,  1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_master.app_config (id, unit_id, status, added_by, added_datetime, config_key, config_value, description) VALUES
    (1,  1, TRUE, 1, NOW(), 'hospital.name',                'SMS Medical College & Attached Hospital, Jaipur', 'Primary display hospital name'),
    (2,  1, TRUE, 1, NOW(), 'hospital.state',               'Rajasthan',                                       'State name for statutory reporting'),
    (3,  1, TRUE, 1, NOW(), 'currency.code',                'INR',                                             'Billing currency ISO code'),
    (4,  1, TRUE, 1, NOW(), 'opd.registration.fee',         '10.00',                                           'Default OPD registration fee in INR'),
    (5,  1, TRUE, 1, NOW(), 'opd.validity.days',            '15',                                              'OPD slip revisit validity in days'),
    (6,  1, TRUE, 1, NOW(), 'ipd.bed.autocharge.hour',      '00:05',                                           'Daily IPD bed auto-charge schedule time'),
    (7,  1, TRUE, 1, NOW(), 'sandbox.integrations.enabled', 'true',                                            'Enable dummy external gateways in dev/demo'),
    (8,  1, TRUE, 1, NOW(), 'abdm.hfr.facility_id',         'IN0810000123',                                    'ABDM Health Facility Registry ID'),
    (9,  1, TRUE, 1, NOW(), 'abdm.sandbox.mode',            'true',                                            'Use ABDM sandbox mock callbacks'),
    (10, 1, TRUE, 1, NOW(), 'pacs.orthanc.url',             'http://orthanc-sandbox.ihms.local:8042',          'PACS DICOM server URL'),
    (11, 1, TRUE, 1, NOW(), 'eraktkosh.unit_id',            'RJ-JAI-001',                                      'e-Raktkosh blood center unit ID'),
    (12, 1, TRUE, 1, NOW(), 'eaushadhi.warehouse_id',       'RMSCL-JAI-001',                                   'RMSCL e-Aushadhi parent warehouse ID')
ON CONFLICT (id) DO NOTHING;

-- Wave 1 M05 Tariff/Package/HealthPlan tables (ensure created if Flyway disabled)
CREATE TABLE IF NOT EXISTS ihms_master.tariff_master (
    id BIGINT NOT NULL PRIMARY KEY, unit_id BIGINT, status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT, updated_unit_id BIGINT, added_by BIGINT, added_datetime TIMESTAMP(3),
    updated_by BIGINT, updated_datetime TIMESTAMP(3), synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    service_id BIGINT NOT NULL, service_name VARCHAR(200) NOT NULL, service_category VARCHAR(64) NOT NULL,
    base_rate NUMERIC(14,2) NOT NULL CHECK (base_rate >= 0),
    copay_percent NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (copay_percent BETWEEN 0 AND 100),
    discount_percent NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (discount_percent BETWEEN 0 AND 100),
    is_bill_disc_applicable BOOLEAN NOT NULL DEFAULT TRUE, package_class VARCHAR(50),
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE'))
);
CREATE SEQUENCE IF NOT EXISTS ihms_master.tariff_master_seq START WITH 100;

CREATE TABLE IF NOT EXISTS ihms_master.package_master (
    id BIGINT NOT NULL PRIMARY KEY, unit_id BIGINT, status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT, updated_unit_id BIGINT, added_by BIGINT, added_datetime TIMESTAMP(3),
    updated_by BIGINT, updated_datetime TIMESTAMP(3), synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    package_code VARCHAR(64) NOT NULL, package_name VARCHAR(200) NOT NULL, description VARCHAR(500),
    total_value NUMERIC(14,2) NOT NULL CHECK (total_value >= 0),
    sell_price NUMERIC(14,2) NOT NULL CHECK (sell_price > 0),
    services_json TEXT NOT NULL DEFAULT '[]', plans_json TEXT NOT NULL DEFAULT '[]',
    class_rates_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_package_master_unit_code UNIQUE (unit_id, package_code)
);
CREATE SEQUENCE IF NOT EXISTS ihms_master.package_master_seq START WITH 100;

CREATE TABLE IF NOT EXISTS ihms_master.health_plan_master (
    id BIGINT NOT NULL PRIMARY KEY, unit_id BIGINT, status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT, updated_unit_id BIGINT, added_by BIGINT, added_datetime TIMESTAMP(3),
    updated_by BIGINT, updated_datetime TIMESTAMP(3), synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    plan_code VARCHAR(64) NOT NULL, plan_name VARCHAR(200) NOT NULL, company_id BIGINT NOT NULL,
    coverage_percent NUMERIC(5,2) NOT NULL DEFAULT 100 CHECK (coverage_percent BETWEEN 0 AND 100),
    max_coverage_amount NUMERIC(14,2), exclusions_json TEXT NOT NULL DEFAULT '[]',
    is_gender_specific BOOLEAN NOT NULL DEFAULT FALSE, gender_id BIGINT,
    is_card_no_needed BOOLEAN NOT NULL DEFAULT FALSE, is_free BOOLEAN NOT NULL DEFAULT FALSE,
    is_age_required BOOLEAN NOT NULL DEFAULT FALSE, from_age INTEGER, to_age INTEGER,
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_health_plan_master_unit_code UNIQUE (unit_id, plan_code)
);
CREATE SEQUENCE IF NOT EXISTS ihms_master.health_plan_master_seq START WITH 100;

INSERT INTO ihms_master.tariff_master (id, unit_id, status, added_by, added_datetime, service_id, service_name, service_category, base_rate, copay_percent, discount_percent, package_class, doc_status) VALUES
    (1,  1, TRUE, 1, NOW(), 1001, 'OPD General Consultation',           'CONSULTATION', 100.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (2,  1, TRUE, 1, NOW(), 1002, 'OPD Specialist Consultation',        'CONSULTATION', 300.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (3,  1, TRUE, 1, NOW(), 1003, 'Emergency / Casualty Consultation',  'CONSULTATION', 500.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (4,  1, TRUE, 1, NOW(), 1004, 'IPD General Ward Bed (Per Day)',     'BED_CHARGES',  400.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (5,  1, TRUE, 1, NOW(), 1005, 'IPD Semi-Private Room (Per Day)',    'BED_CHARGES',  1200.00, 0, 0, 'SEMI_PRIVATE', 'ACTIVE'),
    (6,  1, TRUE, 1, NOW(), 1006, 'IPD Private Deluxe Room (Per Day)',  'BED_CHARGES',  2500.00, 10, 0, 'DELUXE', 'ACTIVE'),
    (7,  1, TRUE, 1, NOW(), 1007, 'ICU / MICU Bed Charges (Per Day)',   'BED_CHARGES',  4500.00, 0, 0, 'ICU', 'ACTIVE'),
    (8,  1, TRUE, 1, NOW(), 1008, 'NICU Incubator Bed (Per Day)',       'BED_CHARGES',  3500.00, 0, 0, 'ICU', 'ACTIVE'),
    (9,  1, TRUE, 1, NOW(), 2001, 'Complete Blood Count (CBC)',         'LABORATORY',   250.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (10, 1, TRUE, 1, NOW(), 2002, 'Fasting Blood Sugar (FBS)',          'LABORATORY',   120.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (11, 1, TRUE, 1, NOW(), 2003, 'HbA1c (Glycosylated Hemoglobin)',    'LABORATORY',   450.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (12, 1, TRUE, 1, NOW(), 2004, 'Liver Function Test (LFT)',          'LABORATORY',   550.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (13, 1, TRUE, 1, NOW(), 2005, 'Renal Function Test (KFT)',          'LABORATORY',   500.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (14, 1, TRUE, 1, NOW(), 2006, 'Lipid Profile',                      'LABORATORY',   600.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (15, 1, TRUE, 1, NOW(), 2007, 'Thyroid Profile (T3/T4/TSH)',        'LABORATORY',   750.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (16, 1, TRUE, 1, NOW(), 2008, 'Troponin-I Quantitative',            'LABORATORY',   800.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (17, 1, TRUE, 1, NOW(), 3001, 'X-Ray Chest PA View',                'RADIOLOGY',    300.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (18, 1, TRUE, 1, NOW(), 3002, 'USG Whole Abdomen',                  'RADIOLOGY',    900.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (19, 1, TRUE, 1, NOW(), 3003, 'NCCT Brain Plain',                   'RADIOLOGY',    2200.00, 0, 0, 'GENERAL', 'ACTIVE'),
    (20, 1, TRUE, 1, NOW(), 3004, 'HRCT Thorax / Chest',                'RADIOLOGY',    3200.00, 0, 0, 'GENERAL', 'ACTIVE'),
    (21, 1, TRUE, 1, NOW(), 3005, 'MRI Brain / Spine',                  'RADIOLOGY',    5500.00, 0, 0, 'GENERAL', 'ACTIVE'),
    (22, 1, TRUE, 1, NOW(), 4001, '12-Lead ECG',                        'PROCEDURE',    200.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (23, 1, TRUE, 1, NOW(), 4002, '2D Echocardiography',                'PROCEDURE',    1500.00, 0, 0, 'GENERAL', 'ACTIVE'),
    (24, 1, TRUE, 1, NOW(), 4003, 'Haemodialysis Session',              'PROCEDURE',    2200.00, 0, 0, 'GENERAL', 'ACTIVE'),
    (25, 1, TRUE, 1, NOW(), 4004, 'Minor Dressing / Suturing',          'PROCEDURE',    350.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (26, 1, TRUE, 1, NOW(), 5001, 'Major Surgery OT Charges',           'SURGERY',      15000.00,0, 0, 'GENERAL', 'ACTIVE'),
    (27, 1, TRUE, 1, NOW(), 5002, 'Anaesthesia Charges (GA/Spinal)',    'SURGERY',      4500.00, 0, 0, 'GENERAL', 'ACTIVE'),
    (28, 1, TRUE, 1, NOW(), 5003, 'Blood Transfusion Processing (PRBC)','BLOOD_BANK',   1050.00, 0, 0, 'GENERAL', 'ACTIVE'),
    (29, 1, TRUE, 1, NOW(), 6001, 'Physiotherapy Session',              'ALLIED',       250.00,  0, 0, 'GENERAL', 'ACTIVE'),
    (30, 1, TRUE, 1, NOW(), 6002, 'Ambulance BLS (Base 10 km)',         'TRANSPORT',    600.00,  0, 0, 'GENERAL', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_master.package_master (id, unit_id, status, added_by, added_datetime, package_code, package_name, description, total_value, sell_price, services_json, class_rates_json, doc_status) VALUES
    (1, 1, TRUE, 1, NOW(), 'PKG-OBG-NVD',  'Normal Vaginal Delivery Package',       '3-day stay, delivery room, newborn care, basic labs', 14000.00, 11500.00, '[{"serviceId":1004,"qty":3},{"serviceId":2001,"qty":1}]', '[{"wardClass":"GENERAL","rate":11500},{"wardClass":"DELUXE","rate":18500}]', 'ACTIVE'),
    (2, 1, TRUE, 1, NOW(), 'PKG-OBG-LSCS', 'Caesarean Section (LSCS) Package',      '5-day stay, OT, anaesthesia, neonatal care',          28000.00, 23000.00, '[{"serviceId":5001,"qty":1},{"serviceId":5002,"qty":1}]', '[{"wardClass":"GENERAL","rate":23000},{"wardClass":"DELUXE","rate":35000}]', 'ACTIVE'),
    (3, 1, TRUE, 1, NOW(), 'PKG-SUR-LAPC', 'Laparoscopic Cholecystectomy Package',  '3-day stay, lap OT, anaesthesia, histopathology',     32000.00, 27500.00, '[{"serviceId":5001,"qty":1},{"serviceId":5002,"qty":1}]', '[{"wardClass":"GENERAL","rate":27500},{"wardClass":"DELUXE","rate":42000}]', 'ACTIVE'),
    (4, 1, TRUE, 1, NOW(), 'PKG-OPH-CAT',  'Cataract Phacoemulsification + IOL',    'Day-care phaco surgery with foldable IOL',            18000.00, 15000.00, '[{"serviceId":5001,"qty":1}]',                            '[{"wardClass":"GENERAL","rate":15000}]', 'ACTIVE'),
    (5, 1, TRUE, 1, NOW(), 'PKG-ORT-TKR',  'Total Knee Replacement (Unilateral)',   '7-day stay, implant, OT, physiotherapy',              145000.00,125000.00,'[{"serviceId":5001,"qty":1},{"serviceId":6001,"qty":5}]', '[{"wardClass":"GENERAL","rate":125000},{"wardClass":"DELUXE","rate":165000}]', 'ACTIVE'),
    (6, 1, TRUE, 1, NOW(), 'PKG-CRD-PTCA', 'Coronary Angioplasty (Single Stent)',   'Cath lab, DES stent, 3-day ICU/ward stay',            120000.00,98000.00, '[{"serviceId":1007,"qty":2},{"serviceId":4002,"qty":1}]', '[{"wardClass":"ICU","rate":98000}]', 'ACTIVE'),
    (7, 1, TRUE, 1, NOW(), 'PKG-SUR-APP',  'Appendectomy (Laparoscopic/Open)',      '3-day stay, OT, anaesthesia, medications',            24000.00, 19500.00, '[{"serviceId":5001,"qty":1},{"serviceId":5002,"qty":1}]', '[{"wardClass":"GENERAL","rate":19500}]', 'ACTIVE'),
    (8, 1, TRUE, 1, NOW(), 'PKG-MHC-EXEC', 'Executive Preventive Health Checkup',   'CBC, FBS, HbA1c, LFT, KFT, Lipid, TSH, ECG, USG, X-Ray', 4800.00, 2999.00, '[{"serviceId":2001,"qty":1},{"serviceId":2003,"qty":1},{"serviceId":2004,"qty":1},{"serviceId":2005,"qty":1},{"serviceId":2006,"qty":1}]', '[{"wardClass":"GENERAL","rate":2999}]', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_master.health_plan_master (id, unit_id, status, added_by, added_datetime, plan_code, plan_name, company_id, coverage_percent, max_coverage_amount, is_card_no_needed, is_free, doc_status) VALUES
    (1, 1, TRUE, 1, NOW(), 'PLAN-CHIR-25L', 'MAA / Chiranjeevi Cashless 25L',  1, 100.00, 2500000.00, TRUE,  TRUE,  'ACTIVE'),
    (2, 1, TRUE, 1, NOW(), 'PLAN-RGHS-EMP', 'RGHS Serving & Pensioner Plan',   2, 100.00, 1000000.00, TRUE,  TRUE,  'ACTIVE'),
    (3, 1, TRUE, 1, NOW(), 'PLAN-PMJAY-5L', 'Ayushman Bharat PM-JAY 5L',       3, 100.00, 500000.00,  TRUE,  TRUE,  'ACTIVE'),
    (4, 1, TRUE, 1, NOW(), 'PLAN-CGHS-STD', 'CGHS Beneficiaries Cashless',     4, 100.00, 1000000.00, TRUE,  FALSE, 'ACTIVE'),
    (5, 1, TRUE, 1, NOW(), 'PLAN-ESIC-STD', 'ESIC Insured Persons Cashless',   5, 100.00, 500000.00,  TRUE,  FALSE, 'ACTIVE'),
    (6, 1, TRUE, 1, NOW(), 'PLAN-STAR-FLO', 'Star Family Health Optima (90%)', 7, 90.00,  1500000.00, TRUE,  FALSE, 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 5. ADT WARDS, BEDS & MORTUARY CHAMBERS (ihms_adt)
-- ============================================================================

INSERT INTO ihms_adt.m_ward (ward_id, unit_id, status, added_by, added_datetime, name, ward_type, iscensus) VALUES
    (1,  1, TRUE, 1, NOW(), 'General Medicine Male Ward',   'GENERAL',      TRUE),
    (2,  1, TRUE, 1, NOW(), 'General Medicine Female Ward', 'GENERAL',      TRUE),
    (3,  1, TRUE, 1, NOW(), 'General Surgery Male Ward',    'GENERAL',      TRUE),
    (4,  1, TRUE, 1, NOW(), 'General Surgery Female Ward',  'GENERAL',      TRUE),
    (5,  1, TRUE, 1, NOW(), 'Paediatrics Ward',             'PAEDIATRIC',   TRUE),
    (6,  1, TRUE, 1, NOW(), 'Maternity & OBGYN Ward',       'MATERNITY',    TRUE),
    (7,  1, TRUE, 1, NOW(), 'Orthopaedics & Trauma Ward',   'ORTHO',        TRUE),
    (8,  1, TRUE, 1, NOW(), 'Medical ICU (MICU)',           'ICU',          TRUE),
    (9,  1, TRUE, 1, NOW(), 'Surgical ICU (SICU)',          'ICU',          TRUE),
    (10, 1, TRUE, 1, NOW(), 'Neonatal ICU (NICU)',          'NICU',         TRUE),
    (11, 1, TRUE, 1, NOW(), 'Emergency Observation Ward',   'EMERGENCY',    FALSE),
    (12, 1, TRUE, 1, NOW(), 'Private Deluxe Suites',        'PRIVATE',      TRUE)
ON CONFLICT (ward_id) DO UPDATE SET
    name = EXCLUDED.name,
    ward_type = EXCLUDED.ward_type,
    iscensus = EXCLUDED.iscensus;

-- Generate 60 beds (5 beds per ward across wards 1..12)
INSERT INTO ihms_adt.m_bed (bed_id, unit_id, status, added_by, added_datetime, bed_no, ward_id, category, building, occupied, bed_status_id)
SELECT
    ((w.ward_id - 1) * 5) + b.n AS bed_id,
    1, TRUE, 1, NOW(),
    'W' || LPAD(w.ward_id::text, 2, '0') || '-B' || LPAD(b.n::text, 2, '0') AS bed_no,
    w.ward_id,
    w.ward_type,
    CASE WHEN w.ward_id IN (8,9,10) THEN 'Critical Care Block'
         WHEN w.ward_id = 11 THEN 'Trauma Block'
         ELSE 'Charak IPD Block' END,
    FALSE,
    1::smallint
FROM ihms_adt.m_ward w
CROSS JOIN (VALUES (1),(2),(3),(4),(5)) AS b(n)
WHERE w.ward_id BETWEEN 1 AND 12
ON CONFLICT (bed_id) DO UPDATE SET
    bed_no = EXCLUDED.bed_no,
    ward_id = EXCLUDED.ward_id,
    category = EXCLUDED.category,
    building = EXCLUDED.building;

INSERT INTO ihms_adt.mortuary_chambers (id, chamber_no, status) VALUES
    (1, 'MC-01', 'AVAILABLE'),
    (2, 'MC-02', 'AVAILABLE'),
    (3, 'MC-03', 'AVAILABLE'),
    (4, 'MC-04', 'AVAILABLE'),
    (5, 'MC-05', 'AVAILABLE'),
    (6, 'MC-06', 'AVAILABLE'),
    (7, 'MC-07', 'AVAILABLE'),
    (8, 'MC-08', 'AVAILABLE')
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 6. QUEUE COUNTERS & KIOSK DEPARTMENTS (ihms_queue & ihms_kiosk)
-- ============================================================================

INSERT INTO ihms_queue.counter (id, unit_id, status, added_by, added_datetime, code, name, department_id, doctor_id) VALUES
    (1,  1, TRUE, 1, NOW(), 'REG-01',  'OPD Registration Counter 1',   1,  NULL),
    (2,  1, TRUE, 1, NOW(), 'REG-02',  'OPD Registration Counter 2 (Senior/Female)', 4, NULL),
    (3,  1, TRUE, 1, NOW(), 'MED-01',  'General Medicine OPD Desk',    1,  1),
    (4,  1, TRUE, 1, NOW(), 'SUR-01',  'General Surgery OPD Desk',     2,  2),
    (5,  1, TRUE, 1, NOW(), 'PED-01',  'Paediatrics OPD Desk',         3,  3),
    (6,  1, TRUE, 1, NOW(), 'OBG-01',  'OBGYN OPD Desk',               4,  4),
    (7,  1, TRUE, 1, NOW(), 'ORT-01',  'Orthopaedics OPD Desk',        5,  5),
    (8,  1, TRUE, 1, NOW(), 'CRD-01',  'Cardiology OPD Desk',          10, 10),
    (9,  1, TRUE, 1, NOW(), 'EMG-01',  'Emergency Triage Desk',        13, 13),
    (10, 1, TRUE, 1, NOW(), 'PHR-01',  'OPD Pharmacy Dispensing Window 1', 18, NULL),
    (11, 1, TRUE, 1, NOW(), 'LAB-01',  'Central Lab Sample Collection', 16, NULL),
    (12, 1, TRUE, 1, NOW(), 'BIL-01',  'Central Billing & Cash Counter', 1, NULL)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_kiosk.t_kiosk_department (id, name, active) VALUES
    (1,  'General Medicine', TRUE),
    (2,  'General Surgery', TRUE),
    (3,  'Paediatrics', TRUE),
    (4,  'Obstetrics & Gynaecology', TRUE),
    (5,  'Orthopaedics', TRUE),
    (6,  'ENT', TRUE),
    (7,  'Ophthalmology', TRUE),
    (8,  'Dermatology', TRUE),
    (9,  'Cardiology', TRUE),
    (10, 'Neurology', TRUE),
    (11, 'Dental Surgery', TRUE),
    (12, 'Pulmonary Medicine', TRUE)
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 7. OPERATION THEATRE ROOMS (ihms_ot)
-- ============================================================================

INSERT INTO ihms_ot.t_ot_room (room_id, room_name, room_type, is_active, unit_id, added_by, added_datetime) VALUES
    (1, 'Modular Major OT-1 (General Surgery)', 'MAJOR',     TRUE, 1, 1, NOW()),
    (2, 'Modular Major OT-2 (Orthopaedics)',    'ORTHO',     TRUE, 1, 1, NOW()),
    (3, 'Modular Major OT-3 (Cardiothoracic)',  'CARDIAC',   TRUE, 1, 1, NOW()),
    (4, 'Obstetrics & Gynaecology OT-4',        'OBGYN',     TRUE, 1, 1, NOW()),
    (5, 'Emergency & Trauma OT-5 (24x7)',       'EMERGENCY', TRUE, 1, 1, NOW()),
    (6, 'Ophthalmology & ENT Day-Care OT-6',    'MINOR',     TRUE, 1, 1, NOW())
ON CONFLICT (room_id) DO NOTHING;

-- ============================================================================
-- 8. PHARMACY & INVENTORY MASTERS + OPENING STOCK (ihms_item)
-- ============================================================================

INSERT INTO ihms_item.unit_of_measure (id, unit_id, status, added_by, added_datetime, code, description, quantity, is_default, is_scientific) VALUES
    (1,  1, TRUE, 1, NOW(), 'TAB',   'Tablet',          1,  TRUE,  FALSE),
    (2,  1, TRUE, 1, NOW(), 'CAP',   'Capsule',         1,  FALSE, FALSE),
    (3,  1, TRUE, 1, NOW(), 'VIAL',  'Injection Vial',  1,  FALSE, FALSE),
    (4,  1, TRUE, 1, NOW(), 'AMP',   'Ampoule',         1,  FALSE, FALSE),
    (5,  1, TRUE, 1, NOW(), 'BTL',   'Bottle',          1,  FALSE, FALSE),
    (6,  1, TRUE, 1, NOW(), 'STRIP', 'Strip of 10',     10, FALSE, FALSE),
    (7,  1, TRUE, 1, NOW(), 'BOX',   'Box of 100',      100,FALSE, FALSE),
    (8,  1, TRUE, 1, NOW(), 'PKT',   'Packet / Sachet', 1,  FALSE, FALSE),
    (9,  1, TRUE, 1, NOW(), 'NOS',   'Number / Piece',  1,  FALSE, FALSE),
    (10, 1, TRUE, 1, NOW(), 'PAIR',  'Pair',            2,  FALSE, FALSE),
    (11, 1, TRUE, 1, NOW(), 'ML',    'Millilitre',      1,  FALSE, TRUE),
    (12, 1, TRUE, 1, NOW(), 'KIT',   'Diagnostic Kit',  1,  FALSE, FALSE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.storage_type (id, unit_id, status, added_by, added_datetime, kind, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'STORE_AGE', 'AMBIENT',  'Room Temperature (15°C - 25°C)'),
    (2, 1, TRUE, 1, NOW(), 'STORE_AGE', 'COLD28',   'Cold Chain Refrigerated (2°C - 8°C)'),
    (3, 1, TRUE, 1, NOW(), 'STORE_AGE', 'FROZEN',   'Deep Freeze (-20°C)'),
    (4, 1, TRUE, 1, NOW(), 'STORE_AGE', 'NARCOTIC', 'Controlled Narcotic Vault (NDPS)'),
    (5, 1, TRUE, 1, NOW(), 'STORE_AGE', 'FLAMMABLE','Flammable / Spirit Storage')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.item_group (id, unit_id, status, added_by, added_datetime, code, description, prefix, item_type) VALUES
    (1, 1, TRUE, 1, NOW(), 'PHARM', 'Pharmaceuticals & Drugs',       'DRG', 'DRUG'),
    (2, 1, TRUE, 1, NOW(), 'SURG',  'Surgical Consumables & Sutures','SRG', 'CONSUMABLE'),
    (3, 1, TRUE, 1, NOW(), 'LABR',  'Laboratory Reagents & Kits',    'LAB', 'REAGENT'),
    (4, 1, TRUE, 1, NOW(), 'RADC',  'Radiology Films & Contrast',    'RAD', 'CONSUMABLE'),
    (5, 1, TRUE, 1, NOW(), 'GEN',   'General & Linen Supplies',      'GEN', 'GENERAL'),
    (6, 1, TRUE, 1, NOW(), 'EQP',   'Biomedical Capital Equipment',  'EQP', 'ASSET')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.item_category (id, unit_id, status, added_by, added_datetime, item_group_id, code, description, expiry_days) VALUES
    (1,  1, TRUE, 1, NOW(), 1, 'ANALG',  'Analgesics & Antipyretics',     730),
    (2,  1, TRUE, 1, NOW(), 1, 'ANTIB',  'Antibiotics & Antimicrobials',  730),
    (3,  1, TRUE, 1, NOW(), 1, 'IVFLD',  'IV Fluids & Electrolytes',      730),
    (4,  1, TRUE, 1, NOW(), 1, 'CARDI',  'Cardiovascular & Antihypertensives', 730),
    (5,  1, TRUE, 1, NOW(), 1, 'DIAB',   'Antidiabetics & Insulin',       540),
    (6,  1, TRUE, 1, NOW(), 1, 'GASTR',  'Gastrointestinal & PPIs',       730),
    (7,  1, TRUE, 1, NOW(), 1, 'EMERG',  'Emergency & Critical Care Drugs', 540),
    (8,  1, TRUE, 1, NOW(), 1, 'RESP',   'Respiratory & Inhalers',        730),
    (9,  1, TRUE, 1, NOW(), 2, 'SYR',    'Syringes, Needles & IV Cannulas', 1095),
    (10, 1, TRUE, 1, NOW(), 2, 'SUTURE', 'Sutures, Gloves & Dressings',   1095),
    (11, 1, TRUE, 1, NOW(), 3, 'REAG',   'Hematology & Biochemistry Reagents', 365),
    (12, 1, TRUE, 1, NOW(), 6, 'BIOMED', 'Biomedical Diagnostic & ICU Equipment', 3650)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.molecule (id, unit_id, status, added_by, added_datetime, code, description, ingredient_list) VALUES
    (1,  1, TRUE, 1, NOW(), 'MOL-PCM',  'Paracetamol',                  'Acetaminophen'),
    (2,  1, TRUE, 1, NOW(), 'MOL-AMOX', 'Amoxicillin + Clavulanate',    'Amoxicillin 500mg + Clavulanic Acid 125mg'),
    (3,  1, TRUE, 1, NOW(), 'MOL-CEFT', 'Ceftriaxone',                  'Ceftriaxone Sodium'),
    (4,  1, TRUE, 1, NOW(), 'MOL-AZIT', 'Azithromycin',                 'Azithromycin Dihydrate'),
    (5,  1, TRUE, 1, NOW(), 'MOL-PANT', 'Pantoprazole',                 'Pantoprazole Sodium'),
    (6,  1, TRUE, 1, NOW(), 'MOL-METF', 'Metformin',                    'Metformin Hydrochloride'),
    (7,  1, TRUE, 1, NOW(), 'MOL-AMLO', 'Amlodipine',                   'Amlodipine Besylate'),
    (8,  1, TRUE, 1, NOW(), 'MOL-ATOR', 'Atorvastatin',                 'Atorvastatin Calcium'),
    (9,  1, TRUE, 1, NOW(), 'MOL-ASPR', 'Aspirin',                      'Acetylsalicylic Acid'),
    (10, 1, TRUE, 1, NOW(), 'MOL-CLOP', 'Clopidogrel',                  'Clopidogrel Bisulfate'),
    (11, 1, TRUE, 1, NOW(), 'MOL-NS',   'Normal Saline 0.9%',           'Sodium Chloride 0.9% w/v'),
    (12, 1, TRUE, 1, NOW(), 'MOL-RL',   'Ringer Lactate',               'Compound Sodium Lactate'),
    (13, 1, TRUE, 1, NOW(), 'MOL-ONDA', 'Ondansetron',                  'Ondansetron Hydrochloride'),
    (14, 1, TRUE, 1, NOW(), 'MOL-DICL', 'Diclofenac',                   'Diclofenac Sodium'),
    (15, 1, TRUE, 1, NOW(), 'MOL-INS',  'Human Regular Insulin',        'Recombinant Human Insulin 40 IU/mL'),
    (16, 1, TRUE, 1, NOW(), 'MOL-ADRN', 'Adrenaline (Epinephrine)',     'Epinephrine Bitartrate 1mg/mL'),
    (17, 1, TRUE, 1, NOW(), 'MOL-SALB', 'Salbutamol',                   'Salbutamol Sulphate'),
    (18, 1, TRUE, 1, NOW(), 'MOL-ORS',  'WHO Oral Rehydration Salts',   'NaCl + KCl + Sodium Citrate + Dextrose'),
    (19, 1, TRUE, 1, NOW(), 'MOL-PIPT', 'Piperacillin + Tazobactam',    'Piperacillin 4g + Tazobactam 0.5g'),
    (20, 1, TRUE, 1, NOW(), 'MOL-TRNX', 'Tranexamic Acid',              'Tranexamic Acid 500mg')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.brand (id, unit_id, status, added_by, added_datetime, item_category_id, description) VALUES
    (1,  1, TRUE, 1, NOW(), 1,  'RMSCL Generic'),
    (2,  1, TRUE, 1, NOW(), 2,  'Cipla'),
    (3,  1, TRUE, 1, NOW(), 4,  'Sun Pharma'),
    (4,  1, TRUE, 1, NOW(), 2,  'Alkem Laboratories'),
    (5,  1, TRUE, 1, NOW(), 5,  'Lupin'),
    (6,  1, TRUE, 1, NOW(), 6,  'Zydus Lifesciences'),
    (7,  1, TRUE, 1, NOW(), 1,  'Dr. Reddys'),
    (8,  1, TRUE, 1, NOW(), 5,  'Novo Nordisk'),
    (9,  1, TRUE, 1, NOW(), 3,  'Baxter India'),
    (10, 1, TRUE, 1, NOW(), 9,  'BD Medical'),
    (11, 1, TRUE, 1, NOW(), 10, 'Ethicon / J&J'),
    (12, 1, TRUE, 1, NOW(), 10, '3M Healthcare'),
    (13, 1, TRUE, 1, NOW(), 11, 'Sysmex India'),
    (14, 1, TRUE, 1, NOW(), 11, 'Mindray Medical'),
    (15, 1, TRUE, 1, NOW(), 12, 'GE HealthCare')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.supplier (
    id, unit_id, status, added_by, added_datetime, code, description,
    city, state, country, pincode, contact_person1_name, contact_person1_mobile, contact_person1_email,
    drug_licence_number, is_empanelled
) VALUES
    (1, 1, TRUE, 1, NOW(), 'SUP-RMSCL', 'RMSCL State Drug Warehouse, Jaipur', 'Jaipur', 'Rajasthan', 'India', '302006', 'Warehouse Officer', '9829022001', 'ddw.jaipur@rajasthan.gov.in', 'RJ-RMSCL-001', TRUE),
    (2, 1, TRUE, 1, NOW(), 'SUP-JPD',   'Jaipur Pharma Distributors Pvt Ltd', 'Jaipur', 'Rajasthan', 'India', '302001', 'Rakesh Khandelwal', '9829022002', 'orders@jaipurpharma.in',      'RJ-JAI-20B-1042', TRUE),
    (3, 1, TRUE, 1, NOW(), 'SUP-MSH',   'MedSurg Healthcare Supplies',        'Jaipur', 'Rajasthan', 'India', '302015', 'Nitin Agarwal',     '9829022003', 'sales@medsurg.in',            'RJ-JAI-21B-2088', TRUE),
    (4, 1, TRUE, 1, NOW(), 'SUP-APEX',  'Apex Diagnostics & Reagents',        'Jaipur', 'Rajasthan', 'India', '302018', 'Poonam Verma',      '9829022004', 'supply@apexdiag.in',          'RJ-JAI-20B-3310', TRUE),
    (5, 1, TRUE, 1, NOW(), 'SUP-BBS',   'Bharat Biomedical Systems',          'Jaipur', 'Rajasthan', 'India', '302022', 'Sandeep Jain',      '9829022005', 'biomed@bharatmed.in',         NULL, TRUE),
    (6, 1, TRUE, 1, NOW(), 'SUP-RSC',   'Rajasthan Surgical & Consumables',   'Jaipur', 'Rajasthan', 'India', '302003', 'Mohit Sharma',      '9829022006', 'info@rajsurgical.in',         'RJ-JAI-21B-4415', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.store (
    id, unit_id, status, added_by, added_datetime, code, description,
    is_main_store, is_central_store, is_pharmacy_store, is_cssd_store, is_asset_store, is_sub_store,
    indent, goods_received_note, items_sale, items_sale_return, opening_balance,
    eaushadhi_store_id, pharmacy_license_no, phone_no
) VALUES
    (1, 1, TRUE, 1, NOW(), 'STR-CENT', 'Central Medical & Drug Store',       TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, TRUE, TRUE,  FALSE, FALSE, TRUE, 'RMSCL-JAI-001', 'RJ-JAI-DL-2026-001', '0141-2518381'),
    (2, 1, TRUE, 1, NOW(), 'STR-OPDP', 'Main OPD Pharmacy (MNDY Free Drugs)',FALSE, FALSE, TRUE,  FALSE, FALSE, FALSE, TRUE, TRUE,  TRUE,  TRUE,  TRUE, 'RMSCL-JAI-OPD', 'RJ-JAI-DL-2026-002', '0141-2518382'),
    (3, 1, TRUE, 1, NOW(), 'STR-IPDP', 'IPD 24x7 Ward Pharmacy',             FALSE, FALSE, TRUE,  FALSE, FALSE, FALSE, TRUE, FALSE, TRUE,  TRUE,  TRUE, 'RMSCL-JAI-IPD', 'RJ-JAI-DL-2026-003', '0141-2518383'),
    (4, 1, TRUE, 1, NOW(), 'STR-EMG',  'Emergency & ICU Critical Sub-Store', FALSE, FALSE, FALSE, FALSE, FALSE, TRUE,  TRUE, FALSE, FALSE, FALSE, TRUE, NULL, NULL, '0141-2518384'),
    (5, 1, TRUE, 1, NOW(), 'STR-CSSD', 'OT & CSSD Consumables Store',        FALSE, FALSE, FALSE, TRUE,  FALSE, TRUE,  TRUE, FALSE, FALSE, FALSE, TRUE, NULL, NULL, '0141-2518385'),
    (6, 1, TRUE, 1, NOW(), 'STR-LAB',  'Central Lab Reagents & Asset Store', FALSE, FALSE, FALSE, FALSE, TRUE,  TRUE,  TRUE, TRUE,  FALSE, FALSE, TRUE, NULL, NULL, '0141-2518386')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.item (
    id, unit_id, status, added_by, added_datetime, item_code, item_name, brand_name, brand_id, strength,
    molecule_id, item_group_id, item_category_id, storage_type_id, purchase_rate, mrp, sale_price,
    packing_uom_id, stocking_uom_id, conversion_factor, batches_required, reorder_qty, safety_stock,
    is_life_saving, is_high_risk, is_asset, ved_class, hsn_code_id, edl_number
) VALUES
    (1,  1, TRUE, 1, NOW(), 'DRG-001', 'Paracetamol 500 mg Tablet',                'RMSCL Generic', 1,  '500 mg',    1,  1, 1,  1, 0.85,  2.00,  1.50,  6, 1, 10, TRUE, 5000, 2000, FALSE, FALSE, FALSE, 1, '30049099', 'EDL-001'),
    (2,  1, TRUE, 1, NOW(), 'DRG-002', 'Amoxicillin + Clavulanic Acid 625 mg Tab', 'Alkem',         4,  '625 mg',    2,  1, 2,  1, 8.50,  18.00, 14.00, 6, 1, 10, TRUE, 2000, 800,  FALSE, FALSE, FALSE, 1, '30041030', 'EDL-014'),
    (3,  1, TRUE, 1, NOW(), 'DRG-003', 'Ceftriaxone 1 g IV/IM Injection',          'Cipla',         2,  '1 g',       3,  1, 2,  1, 22.00, 58.00, 42.00, 3, 3, 1,  TRUE, 1500, 500,  TRUE,  FALSE, FALSE, 1, '30042019', 'EDL-029'),
    (4,  1, TRUE, 1, NOW(), 'DRG-004', 'Azithromycin 500 mg Tablet',               'Cipla',         2,  '500 mg',    4,  1, 2,  1, 6.20,  16.00, 12.00, 6, 1, 10, TRUE, 2000, 600,  FALSE, FALSE, FALSE, 2, '30042064', 'EDL-031'),
    (5,  1, TRUE, 1, NOW(), 'DRG-005', 'Pantoprazole 40 mg Tablet',                'Zydus',         6,  '40 mg',     5,  1, 6,  1, 1.40,  5.50,  3.50,  6, 1, 10, TRUE, 4000, 1500, FALSE, FALSE, FALSE, 2, '30049099', 'EDL-041'),
    (6,  1, TRUE, 1, NOW(), 'DRG-006', 'Pantoprazole 40 mg IV Injection',          'Zydus',         6,  '40 mg',     5,  1, 6,  1, 18.00, 48.00, 35.00, 3, 3, 1,  TRUE, 1500, 500,  FALSE, FALSE, FALSE, 1, '30049099', 'EDL-042'),
    (7,  1, TRUE, 1, NOW(), 'DRG-007', 'Metformin 500 mg SR Tablet',               'Lupin',         5,  '500 mg',    6,  1, 5,  1, 1.10,  3.20,  2.20,  6, 1, 10, TRUE, 5000, 2000, FALSE, FALSE, FALSE, 1, '30049099', 'EDL-105'),
    (8,  1, TRUE, 1, NOW(), 'DRG-008', 'Amlodipine 5 mg Tablet',                   'Sun Pharma',    3,  '5 mg',      7,  1, 4,  1, 0.90,  2.80,  1.90,  6, 1, 10, TRUE, 5000, 2000, FALSE, FALSE, FALSE, 1, '30049099', 'EDL-112'),
    (9,  1, TRUE, 1, NOW(), 'DRG-009', 'Atorvastatin 20 mg Tablet',                'Sun Pharma',    3,  '20 mg',     8,  1, 4,  1, 2.40,  7.50,  5.00,  6, 1, 10, TRUE, 3000, 1000, FALSE, FALSE, FALSE, 2, '30049099', 'EDL-118'),
    (10, 1, TRUE, 1, NOW(), 'DRG-010', 'Aspirin 75 mg Gastro-Resistant Tablet',    'RMSCL Generic', 1,  '75 mg',     9,  1, 4,  1, 0.45,  1.20,  0.90,  6, 1, 10, TRUE, 4000, 1500, TRUE,  FALSE, FALSE, 1, '30049099', 'EDL-121'),
    (11, 1, TRUE, 1, NOW(), 'DRG-011', 'Clopidogrel 75 mg Tablet',                 'Sun Pharma',    3,  '75 mg',     10, 1, 4,  1, 2.80,  8.50,  6.00,  6, 1, 10, TRUE, 2500, 800,  TRUE,  FALSE, FALSE, 1, '30049099', 'EDL-122'),
    (12, 1, TRUE, 1, NOW(), 'DRG-012', 'Normal Saline 0.9% 500 mL IV Bottle',      'Baxter India',  9,  '0.9% 500mL',11, 1, 3,  1, 18.00, 38.00, 28.00, 5, 5, 1,  TRUE, 3000, 1000, TRUE,  FALSE, FALSE, 1, '30049099', 'EDL-088'),
    (13, 1, TRUE, 1, NOW(), 'DRG-013', 'Ringer Lactate 500 mL IV Bottle',          'Baxter India',  9,  '500 mL',    12, 1, 3,  1, 20.00, 42.00, 30.00, 5, 5, 1,  TRUE, 2500, 1000, TRUE,  FALSE, FALSE, 1, '30049099', 'EDL-089'),
    (14, 1, TRUE, 1, NOW(), 'DRG-014', 'Ondansetron 4 mg/2 mL Injection',          'Cipla',         2,  '4 mg',      13, 1, 6,  1, 7.50,  18.00, 14.00, 4, 4, 1,  TRUE, 1500, 500,  FALSE, FALSE, FALSE, 2, '30049099', 'EDL-045'),
    (15, 1, TRUE, 1, NOW(), 'DRG-015', 'Diclofenac Sodium 75 mg/3 mL Injection',   'Dr. Reddys',    7,  '75 mg',     14, 1, 1,  1, 6.00,  16.00, 12.00, 4, 4, 1,  TRUE, 1500, 500,  FALSE, FALSE, FALSE, 2, '30049099', 'EDL-006'),
    (16, 1, TRUE, 1, NOW(), 'DRG-016', 'Human Regular Insulin 40 IU/mL (10 mL)',   'Novo Nordisk',  8,  '40 IU/mL',  15, 1, 5,  2, 95.00, 175.00,140.00,3, 3, 1,  TRUE, 400,  150,  TRUE,  TRUE,  FALSE, 1, '30043110', 'EDL-108'),
    (17, 1, TRUE, 1, NOW(), 'DRG-017', 'Adrenaline 1 mg/1 mL Emergency Ampoule',   'RMSCL Generic', 1,  '1 mg/mL',   16, 1, 7,  1, 9.00,  22.00, 16.00, 4, 4, 1,  TRUE, 600,  250,  TRUE,  TRUE,  FALSE, 1, '30049099', 'EDL-201'),
    (18, 1, TRUE, 1, NOW(), 'DRG-018', 'Salbutamol 100 mcg MDI Inhaler',           'Cipla',         2,  '100 mcg',   17, 1, 8,  1, 65.00, 135.00,105.00,9, 9, 1,  TRUE, 500,  200,  TRUE,  FALSE, FALSE, 1, '30049099', 'EDL-155'),
    (19, 1, TRUE, 1, NOW(), 'DRG-019', 'WHO ORS Powder 21.8 g Sachet',             'RMSCL Generic', 1,  '21.8 g',    18, 1, 3,  1, 4.00,  12.00, 8.00,  8, 8, 1,  TRUE, 5000, 2000, FALSE, FALSE, FALSE, 1, '30049099', 'EDL-092'),
    (20, 1, TRUE, 1, NOW(), 'DRG-020', 'Piperacillin + Tazobactam 4.5 g Vial',     'Alkem',         4,  '4.5 g',     19, 1, 2,  1, 95.00, 240.00,175.00,3, 3, 1,  TRUE, 600,  200,  TRUE,  TRUE,  FALSE, 1, '30041090', 'EDL-034'),
    (21, 1, TRUE, 1, NOW(), 'DRG-021', 'Tranexamic Acid 500 mg/5 mL Injection',    'Cipla',         2,  '500 mg',    20, 1, 7,  1, 28.00, 68.00, 50.00, 4, 4, 1,  TRUE, 500,  150,  TRUE,  FALSE, FALSE, 1, '30049099', 'EDL-205'),
    (22, 1, TRUE, 1, NOW(), 'SRG-001', 'Disposable Syringe 5 mL with 23G Needle',  'BD Medical',    10, '5 mL',      NULL,2, 9,  1, 3.20,  8.00,  6.00,  7, 9, 100,TRUE, 10000,4000, FALSE, FALSE, FALSE, 1, '90183100', 'SUR-001'),
    (23, 1, TRUE, 1, NOW(), 'SRG-002', 'IV Cannula 20G Pink with Injection Port',  'BD Medical',    10, '20G',       NULL,2, 9,  1, 18.00, 45.00, 32.00, 9, 9, 1,  TRUE, 3000, 1000, FALSE, FALSE, FALSE, 1, '90183930', 'SUR-004'),
    (24, 1, TRUE, 1, NOW(), 'SRG-003', 'Sterile Surgical Gloves Size 7.5 (Pair)',  '3M Healthcare', 12, '7.5',       NULL,2, 10, 1, 16.00, 38.00, 28.00, 10,10,1,  TRUE, 4000, 1500, FALSE, FALSE, FALSE, 1, '40151100', 'SUR-011'),
    (25, 1, TRUE, 1, NOW(), 'SRG-004', 'Vicryl 2-0 Absorbable Braided Suture',     'Ethicon / J&J', 11, '2-0 75cm',  NULL,2, 10, 1, 240.00,480.00,380.00,9, 9, 1,  TRUE, 500,  150,  FALSE, FALSE, FALSE, 2, '30061010', 'SUR-021'),
    (26, 1, TRUE, 1, NOW(), 'SRG-005', 'Sterile Gauze Swab 10x10 cm (Pack of 10)', '3M Healthcare', 12, '10x10 cm',  NULL,2, 10, 1, 22.00, 48.00, 36.00, 8, 8, 1,  TRUE, 2000, 800,  FALSE, FALSE, FALSE, 2, '30059040', 'SUR-030'),
    (27, 1, TRUE, 1, NOW(), 'LAB-001', 'CBC Hematology Diluent & Lyse Kit',        'Sysmex India',  13, '20L Pack',  NULL,3, 11, 1, 4200.00,5500.00,5000.00,12,12,1,TRUE, 20,   8,    FALSE, FALSE, FALSE, 1, '38220090', NULL),
    (28, 1, TRUE, 1, NOW(), 'LAB-002', 'Biochemistry LFT/KFT Reagent Pack',        'Mindray Medical',14,'200 Tests', NULL,3, 11, 2, 3600.00,4800.00,4400.00,12,12,1,TRUE, 25,   10,   FALSE, FALSE, FALSE, 1, '38220090', NULL),
    (29, 1, TRUE, 1, NOW(), 'EQP-001', 'ICU Ventilator & Multipara System Asset',  'GE HealthCare', 15, 'Standard',  NULL,6, 12, 1, 850000.00,850000.00,850000.00,9,9,1,FALSE,1,1,TRUE,FALSE,TRUE,1,'90192090',NULL),
    (30, 1, TRUE, 1, NOW(), 'EQP-002', 'Diagnostic Imaging & OT Capital Asset',    'GE HealthCare', 15, 'Standard',  NULL,6, 12, 1, 1200000.00,1200000.00,1200000.00,9,9,1,FALSE,1,1,TRUE,FALSE,TRUE,1,'90221490',NULL)
ON CONFLICT (id) DO NOTHING;

-- Active batches & stock balances for pharmacy/consumables (items 1..28) in Central Store (1) & OPD Pharmacy (2)
INSERT INTO ihms_item.item_batch (
    id, unit_id, status, added_by, added_datetime, item_id, batch_code,
    manufacturing_date, expiry_date, quantity, conversion_factor, purchase_rate, mrp, landed_rate
)
SELECT
    i.id, 1, TRUE, 1, NOW(), i.id,
    'BCH-2026-' || LPAD(i.id::text, 3, '0'),
    CURRENT_DATE - INTERVAL '60 days',
    CURRENT_DATE + INTERVAL '540 days',
    5000, COALESCE(i.conversion_factor, 1), i.purchase_rate, i.mrp, i.purchase_rate
FROM ihms_item.item i WHERE i.id BETWEEN 1 AND 28
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_item.item_stock_balance (
    store_id, item_id, batch_id, qty_in_hand, blocked_qty, available_qty,
    safety_stock, unit_id, status, added_by, added_datetime
)
SELECT
    2, i.id, i.id, 2500, 0, 2500, COALESCE(i.safety_stock, 200), 1, TRUE, 1, NOW()
FROM ihms_item.item i WHERE i.id BETWEEN 1 AND 26
ON CONFLICT (store_id, item_id, batch_id) DO NOTHING;

INSERT INTO ihms_item.item_stock_balance (
    store_id, item_id, batch_id, qty_in_hand, blocked_qty, available_qty,
    safety_stock, unit_id, status, added_by, added_datetime
)
SELECT
    1, i.id, i.id, 8000, 0, 8000, COALESCE(i.safety_stock, 500), 1, TRUE, 1, NOW()
FROM ihms_item.item i WHERE i.id BETWEEN 1 AND 28
ON CONFLICT (store_id, item_id, batch_id) DO NOTHING;

INSERT INTO ihms_item.item_reorder_policy (id, unit_id, status, added_by, added_datetime, store_id, item_id, reorder_level, safety_stock, reorder_value, is_automatic)
SELECT i.id, 1, TRUE, 1, NOW(), 2, i.id, COALESCE(i.reorder_qty, 500), COALESCE(i.safety_stock, 200), COALESCE(i.reorder_qty, 500), TRUE
FROM ihms_item.item i WHERE i.id BETWEEN 1 AND 26
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 9. LAB, RADIOLOGY & CLINICAL ORDER MASTERS (ihms_lab, ihms_rad, ihms_ordering)
-- ============================================================================

-- Wave 2 Lab Test Master table (ensure created if Flyway disabled)
CREATE TABLE IF NOT EXISTS ihms_lab.t_lab_test_master (
    test_id BIGINT NOT NULL PRIMARY KEY, test_code VARCHAR(32) NOT NULL UNIQUE,
    test_name VARCHAR(200) NOT NULL, department VARCHAR(64) NOT NULL,
    sample_type VARCHAR(64) NOT NULL, container_type VARCHAR(64) NOT NULL,
    turnaround_time INTEGER NOT NULL DEFAULT 4, rate NUMERIC(12,2) NOT NULL DEFAULT 0,
    is_outsourced BOOLEAN NOT NULL DEFAULT FALSE, reference_range VARCHAR(120),
    critical_low NUMERIC(12,4), critical_high NUMERIC(12,4),
    normal_low NUMERIC(12,4), normal_high NUMERIC(12,4), unit VARCHAR(32),
    status BOOLEAN NOT NULL DEFAULT TRUE, added_datetime TIMESTAMP(3) DEFAULT NOW()
);
CREATE SEQUENCE IF NOT EXISTS ihms_lab.t_lab_test_master_seq START WITH 100;

INSERT INTO ihms_lab.t_lab_test_master (
    test_id, test_code, test_name, department, sample_type, container_type,
    turnaround_time, rate, is_outsourced, reference_range, critical_low, critical_high, normal_low, normal_high, unit
) VALUES
    (1,  'CBC',    'Complete Blood Count (Hemoglobin)',   'HEMATOLOGY',         'Whole Blood', 'EDTA Purple Top', 2,  250.00, FALSE, '12.0 - 17.0', 7.0, 20.0, 12.0, 17.0, 'g/dL'),
    (2,  'FBS',    'Fasting Blood Sugar',                 'BIOCHEMISTRY',       'Plasma',      'Fluoride Grey Top', 2, 120.00, FALSE, '70 - 100', 50.0, 400.0, 70.0, 100.0, 'mg/dL'),
    (3,  'HBA1C',  'Glycosylated Hemoglobin (HbA1c)',     'BIOCHEMISTRY',       'Whole Blood', 'EDTA Purple Top', 4,  450.00, FALSE, '4.0 - 5.6', NULL, 12.0, 4.0, 5.6, '%'),
    (4,  'LFT',    'Liver Function Test (Total Bilirubin)','BIOCHEMISTRY',      'Serum',       'SST Yellow Top',  4,  550.00, FALSE, '0.2 - 1.2', NULL, 15.0, 0.2, 1.2, 'mg/dL'),
    (5,  'RFT',    'Renal Function Test (Creatinine)',    'BIOCHEMISTRY',       'Serum',       'SST Yellow Top',  4,  500.00, FALSE, '0.6 - 1.3', NULL, 7.0, 0.6, 1.3, 'mg/dL'),
    (6,  'ELEC',   'Serum Electrolytes (Potassium)',      'BIOCHEMISTRY',       'Serum',       'SST Yellow Top',  2,  400.00, FALSE, '3.5 - 5.1', 2.5, 6.5, 3.5, 5.1, 'mEq/L'),
    (7,  'LIPID',  'Lipid Profile (Total Cholesterol)',   'BIOCHEMISTRY',       'Serum',       'SST Yellow Top',  6,  600.00, FALSE, '< 200', NULL, NULL, 0.0, 200.0, 'mg/dL'),
    (8,  'TSH',    'Thyroid Stimulating Hormone (TSH)',   'IMMUNOLOGY',         'Serum',       'SST Yellow Top',  6,  350.00, FALSE, '0.4 - 4.5', NULL, NULL, 0.4, 4.5, 'uIU/mL'),
    (9,  'TROP',   'Troponin-I Quantitative',             'BIOCHEMISTRY',       'Serum',       'SST Yellow Top',  1,  800.00, FALSE, '< 0.04', NULL, 0.4, 0.0, 0.04, 'ng/mL'),
    (10, 'URINE',  'Urine Routine & Microscopy',          'CLINICAL_PATHOLOGY', 'Urine',       'Sterile Container', 2, 150.00, FALSE, 'Normal', NULL, NULL, NULL, NULL, NULL),
    (11, 'DENGUE', 'Dengue NS1 Antigen & IgM',            'MICROBIOLOGY',       'Serum',       'SST Yellow Top',  4,  650.00, FALSE, 'Negative', NULL, NULL, NULL, NULL, NULL),
    (12, 'RTPCR',  'COVID-19 / Respiratory RT-PCR',       'MOLECULAR',          'NP Swab',     'VTM Tube',        12, 500.00, TRUE,  'Negative', NULL, NULL, NULL, NULL, NULL),
    (13, 'ESR',    'Erythrocyte Sedimentation Rate',      'HEMATOLOGY',         'Whole Blood', 'Citrate Black Top', 2, 120.00, FALSE, '0 - 20', NULL, NULL, 0.0, 20.0, 'mm/hr'),
    (14, 'PTINR',  'Prothrombin Time & INR',              'HEMATOLOGY',         'Plasma',      'Citrate Blue Top', 2, 300.00, FALSE, '0.8 - 1.2', NULL, 5.0, 0.8, 1.2, 'INR'),
    (15, 'URIC',   'Serum Uric Acid',                     'BIOCHEMISTRY',       'Serum',       'SST Yellow Top',  4,  220.00, FALSE, '3.5 - 7.2', NULL, NULL, 3.5, 7.2, 'mg/dL'),
    (16, 'VITD',   'Vitamin D (25-Hydroxy)',              'IMMUNOLOGY',         'Serum',       'SST Yellow Top',  8,  1100.00,FALSE, '30 - 100', 10.0, 150.0, 30.0, 100.0, 'ng/mL'),
    (17, 'VITB12', 'Vitamin B12',                         'IMMUNOLOGY',         'Serum',       'SST Yellow Top',  8,  850.00, FALSE, '200 - 900', 100.0, NULL, 200.0, 900.0, 'pg/mL'),
    (18, 'MALARIA','Malaria Antigen Rapid Card (Pf/Pv)',  'MICROBIOLOGY',       'Whole Blood', 'EDTA Purple Top', 1,  250.00, FALSE, 'Negative', NULL, NULL, NULL, NULL, NULL),
    (19, 'CRP',    'C-Reactive Protein (Quantitative)',   'IMMUNOLOGY',         'Serum',       'SST Yellow Top',  3,  450.00, FALSE, '< 5.0', NULL, 200.0, 0.0, 5.0, 'mg/L'),
    (20, 'BLDCUL', 'Blood Culture & Sensitivity (Aerobic)','MICROBIOLOGY',      'Whole Blood', 'BacT/ALERT Bottle', 48, 750.00, FALSE, 'No Growth', NULL, NULL, NULL, NULL, NULL)
ON CONFLICT (test_id) DO NOTHING;

INSERT INTO ihms_lab.t_machineconfiguration (machine_id, unit_id, status, added_by, added_datetime, name, protocol, active) VALUES
    (1, 1, TRUE, 1, NOW(), 'Sysmex XN-550 Hematology Analyzer',       'HL7',  TRUE),
    (2, 1, TRUE, 1, NOW(), 'Mindray BS-480 Biochemistry Analyzer',    'HL7',  TRUE),
    (3, 1, TRUE, 1, NOW(), 'Roche Cobas e411 Immunoassay Analyzer',   'ASTM', TRUE),
    (4, 1, TRUE, 1, NOW(), 'Radiometer ABL800 Flex ABG Analyzer',     'HL7',  TRUE),
    (5, 1, TRUE, 1, NOW(), 'bioMerieux BacT/ALERT 3D Microbiology',   'ASTM', TRUE)
ON CONFLICT (machine_id) DO NOTHING;

INSERT INTO ihms_lab.t_report_print_template (template_id, unit_id, status, added_by, added_datetime, code, description, template_content, is_clinical, template_type) VALUES
    (1, 1, TRUE, 1, NOW(), 'LAB_STD_RPT',  'Standard Pathology Lab Report',      '<html><body><h2>${hospitalName} — Central Pathology Report</h2><p>Patient: ${patientName} (${mrn}) | Booking: ${bookingNo}</p><div>${resultsTable}</div><p>Verified By: ${pathologist}</p></body></html>', TRUE, 'REPORT'),
    (2, 1, TRUE, 1, NOW(), 'LAB_CBC_RPT',  'Hematology CBC Report',              '<html><body><h2>${hospitalName} — Hematology (CBC)</h2><p>Patient: ${patientName} | Sample: ${sampleBarcode}</p><div>${resultsTable}</div></body></html>', TRUE, 'REPORT'),
    (3, 1, TRUE, 1, NOW(), 'DISCH_SUM',    'IPD Discharge Summary Template',     '<html><body><h2>${hospitalName} — Discharge Summary</h2><p>Patient: ${patientName} | IPD: ${ipdNo} | Ward: ${wardName}</p><p>Diagnosis: ${diagnosis}</p><p>Advice: ${dischargeAdvice}</p></body></html>', TRUE, 'REPORT'),
    (4, 1, TRUE, 1, NOW(), 'SAMPLE_BARCODE','Lab Sample Tube Barcode Label',     '<div><strong>${mrn}</strong> | ${patientName} | ${sampleBarcode}</div>', FALSE, 'BARCODE'),
    (5, 1, TRUE, 1, NOW(), 'BILL_RECEIPT', 'Hospital Billing & Payment Receipt', '<html><body><h2>${hospitalName} — Official Receipt</h2><p>Receipt No: ${receiptNo} | Bill: ${billNo} | Paid: INR ${amount}</p></body></html>', FALSE, 'RECEIPT')
ON CONFLICT (template_id) DO NOTHING;

-- Wave 2 Radiology Study Master table (ensure created if Flyway disabled)
CREATE TABLE IF NOT EXISTS ihms_rad.t_rad_study_master (
    item_id BIGINT NOT NULL PRIMARY KEY, item_code VARCHAR(32) NOT NULL UNIQUE,
    item_name VARCHAR(200) NOT NULL, modality VARCHAR(16) NOT NULL CHECK (modality IN ('XRAY', 'CT', 'MRI', 'US')),
    department VARCHAR(64) NOT NULL DEFAULT 'RADIOLOGY', tat INTEGER NOT NULL DEFAULT 4,
    rate NUMERIC(12,2) NOT NULL DEFAULT 0, status BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE SEQUENCE IF NOT EXISTS ihms_rad.t_rad_study_master_seq START WITH 100;

INSERT INTO ihms_rad.t_rad_study_master (item_id, item_code, item_name, modality, department, tat, rate) VALUES
    (1,  'XR-CHEST',   'X-Ray Chest PA View',            'XRAY', 'RADIOLOGY', 1, 300.00),
    (2,  'XR-KNEE',    'X-Ray Knee AP & Lateral',        'XRAY', 'RADIOLOGY', 1, 350.00),
    (3,  'XR-SPINE',   'X-Ray Lumbo-Sacral Spine',       'XRAY', 'RADIOLOGY', 2, 400.00),
    (4,  'CT-BRAIN',   'CT Brain Plain (NCCT)',          'CT',   'RADIOLOGY', 4, 2200.00),
    (5,  'CT-CHEST',   'HRCT Thorax / Chest',            'CT',   'RADIOLOGY', 4, 3200.00),
    (6,  'CT-ABD',     'CECT Whole Abdomen',             'CT',   'RADIOLOGY', 6, 4500.00),
    (7,  'MRI-BRAIN',  'MRI Brain Plain',                'MRI',  'RADIOLOGY', 8, 5500.00),
    (8,  'MRI-LSPINE', 'MRI Lumbar Spine',               'MRI',  'RADIOLOGY', 8, 5800.00),
    (9,  'US-ABD',     'USG Whole Abdomen',              'US',   'RADIOLOGY', 2, 900.00),
    (10, 'US-PELVIS',  'USG Pelvis / Obstetric',         'US',   'RADIOLOGY', 2, 850.00),
    (11, 'XR-PELVIS',  'X-Ray Pelvis with Both Hips AP', 'XRAY', 'RADIOLOGY', 1, 350.00),
    (12, 'CT-KUB',     'NCCT KUB (Renal Calculus)',      'CT',   'RADIOLOGY', 4, 2800.00),
    (13, 'MRI-KNEE',   'MRI Knee Joint',                 'MRI',  'RADIOLOGY', 8, 5600.00),
    (14, 'US-DOPPLER', 'Colour Doppler Lower Limb Venous','US',  'RADIOLOGY', 3, 1800.00),
    (15, 'US-NECK',    'USG Neck & Thyroid',             'US',   'RADIOLOGY', 2, 950.00)
ON CONFLICT (item_id) DO NOTHING;

INSERT INTO ihms_rad.t_rad_template (id, unit_id, status, added_by, added_datetime, template_code, modality, body_template, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'RAD-CXR-N',  'XRAY', 'FINDINGS: Both lung fields are clear. Cardiothoracic ratio is normal. Both CP angles are clear. Bony thorax intact.\nIMPRESSION: Normal Chest X-Ray PA study.', 'Normal Chest X-Ray PA'),
    (2, 1, TRUE, 1, NOW(), 'RAD-CTB-N',  'CT',   'FINDINGS: Cerebral parenchyma shows normal attenuation. Ventricles and cisterns are normal. No intracranial haemorrhage or midline shift.\nIMPRESSION: Normal NCCT Brain.', 'Normal NCCT Brain'),
    (3, 1, TRUE, 1, NOW(), 'RAD-USG-N',  'US',   'FINDINGS: Liver normal in size and echotexture. Gall bladder distended, no calculi. Pancreas, spleen, and both kidneys normal. No free fluid.\nIMPRESSION: Normal USG Whole Abdomen.', 'Normal USG Abdomen'),
    (4, 1, TRUE, 1, NOW(), 'RAD-MRI-LS', 'MRI',  'FINDINGS: Normal lumbar lordosis. Vertebral body heights and marrow signals preserved. Conus ends at L1. No significant disc herniation.\nIMPRESSION: Normal MRI Lumbar Spine.', 'Normal MRI Lumbar Spine'),
    (5, 1, TRUE, 1, NOW(), 'RAD-HRCT',   'CT',   'FINDINGS: Both lungs show normal parenchymal attenuation. No consolidation, ground-glass opacity, or pleural effusion. Mediastinal structures unremarkable.\nIMPRESSION: Normal HRCT Thorax.', 'Normal HRCT Thorax'),
    (6, 1, TRUE, 1, NOW(), 'RAD-USG-OB', 'US',   'FINDINGS: Single live intrauterine gestation. Fetal cardiac activity present. Placenta normal. Amniotic fluid index within normal limits.\nIMPRESSION: Normal Obstetric Ultrasound.', 'Normal Obstetric USG')
ON CONFLICT (id) DO NOTHING;

-- Wave 1 Order Sets & CWF/SCWF tables (ensure created if Flyway disabled)
CREATE TABLE IF NOT EXISTS ihms_ordering.order_set (
    id BIGINT NOT NULL PRIMARY KEY, unit_id BIGINT, status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT, updated_unit_id BIGINT, added_by BIGINT, added_datetime TIMESTAMP(3),
    updated_by BIGINT, updated_datetime TIMESTAMP(3), synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    code VARCHAR(64) NOT NULL, name VARCHAR(200) NOT NULL, category VARCHAR(32) NOT NULL,
    description VARCHAR(500), diagnosis_id BIGINT, items_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_order_set_unit_code UNIQUE (unit_id, code)
);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.order_set_seq START WITH 100;

CREATE TABLE IF NOT EXISTS ihms_ordering.cwf_definition (
    cwf_id BIGINT NOT NULL PRIMARY KEY, unit_id BIGINT, status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT, updated_unit_id BIGINT, added_by BIGINT, added_datetime TIMESTAMP(3),
    updated_by BIGINT, updated_datetime TIMESTAMP(3), synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    cwf_name VARCHAR(200) NOT NULL, service_type VARCHAR(32) NOT NULL, speciality_id BIGINT,
    diagnosis_id BIGINT, steps_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE'))
);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.cwf_definition_seq START WITH 100;

CREATE TABLE IF NOT EXISTS ihms_ordering.scwf_definition (
    scwf_id BIGINT NOT NULL PRIMARY KEY, unit_id BIGINT, status BOOLEAN NOT NULL DEFAULT TRUE,
    created_unit_id BIGINT, updated_unit_id BIGINT, added_by BIGINT, added_datetime TIMESTAMP(3),
    updated_by BIGINT, updated_datetime TIMESTAMP(3), synchronized BOOLEAN NOT NULL DEFAULT FALSE,
    scwf_name VARCHAR(200) NOT NULL, service_type VARCHAR(32) NOT NULL, condition_expr VARCHAR(500) NOT NULL,
    steps_json TEXT NOT NULL DEFAULT '[]',
    doc_status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' CHECK (doc_status IN ('ACTIVE', 'INACTIVE'))
);
CREATE SEQUENCE IF NOT EXISTS ihms_ordering.scwf_definition_seq START WITH 100;

INSERT INTO ihms_ordering.order_set (id, unit_id, status, added_by, added_datetime, code, name, category, description, items_json, doc_status) VALUES
    (1, 1, TRUE, 1, NOW(), 'OS-FEVER',  'Acute Febrile Illness / Dengue Panel', 'LAB',   'CBC, Dengue NS1, Malaria Card, LFT, Urine R/M', '[{"serviceCode":"CBC","type":"LAB"},{"serviceCode":"DENGUE","type":"LAB"},{"serviceCode":"MALARIA","type":"LAB"},{"serviceCode":"LFT","type":"LAB"}]', 'ACTIVE'),
    (2, 1, TRUE, 1, NOW(), 'OS-ACS',    'Acute Chest Pain / ACS Workup',        'MIXED', 'Troponin-I, CBC, Electrolytes, ECG, Chest X-Ray', '[{"serviceCode":"TROP","type":"LAB"},{"serviceCode":"ELEC","type":"LAB"},{"serviceCode":"XR-CHEST","type":"RAD"}]', 'ACTIVE'),
    (3, 1, TRUE, 1, NOW(), 'OS-ANC',    'Antenatal First Trimester Booking',    'MIXED', 'CBC, FBS, TSH, Urine R/M, Obstetric USG', '[{"serviceCode":"CBC","type":"LAB"},{"serviceCode":"FBS","type":"LAB"},{"serviceCode":"TSH","type":"LAB"},{"serviceCode":"US-PELVIS","type":"RAD"}]', 'ACTIVE'),
    (4, 1, TRUE, 1, NOW(), 'OS-PREOP',  'Pre-Operative Surgical Clearance',     'MIXED', 'CBC, PT/INR, RFT, LFT, FBS, Chest X-Ray', '[{"serviceCode":"CBC","type":"LAB"},{"serviceCode":"PTINR","type":"LAB"},{"serviceCode":"RFT","type":"LAB"},{"serviceCode":"XR-CHEST","type":"RAD"}]', 'ACTIVE'),
    (5, 1, TRUE, 1, NOW(), 'OS-DIAB',   'Diabetes Mellitus Quarterly Review',   'LAB',   'FBS, HbA1c, RFT, Lipid Profile, Urine R/M', '[{"serviceCode":"FBS","type":"LAB"},{"serviceCode":"HBA1C","type":"LAB"},{"serviceCode":"RFT","type":"LAB"},{"serviceCode":"LIPID","type":"LAB"}]', 'ACTIVE'),
    (6, 1, TRUE, 1, NOW(), 'OS-SEPSIS', 'ICU Sepsis Hour-1 Bundle',             'LAB',   'CBC, CRP, RFT, LFT, Blood Culture, Electrolytes', '[{"serviceCode":"CBC","type":"LAB"},{"serviceCode":"CRP","type":"LAB"},{"serviceCode":"BLDCUL","type":"LAB"},{"serviceCode":"ELEC","type":"LAB"}]', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_ordering.cwf_definition (cwf_id, unit_id, status, added_by, added_datetime, cwf_name, service_type, speciality_id, steps_json, doc_status) VALUES
    (1, 1, TRUE, 1, NOW(), 'High-End Imaging Approval (CT/MRI)', 'RAD', 15, '[{"stepOrder":1,"stepName":"Resident Justification","role":"DOCTOR","isMandatory":true},{"stepOrder":2,"stepName":"Radiologist Protocol Review","role":"RADIOLOGIST","isMandatory":true}]', 'ACTIVE'),
    (2, 1, TRUE, 1, NOW(), 'Outsourced Molecular Test Workflow', 'LAB', 16, '[{"stepOrder":1,"stepName":"Pathologist Verification","role":"PATHOLOGIST","isMandatory":true},{"stepOrder":2,"stepName":"Sample Dispatch Approval","role":"LAB_TECH","isMandatory":true}]', 'ACTIVE'),
    (3, 1, TRUE, 1, NOW(), 'Restricted Antibiotic Stewardship',  'PHARMACY', 1, '[{"stepOrder":1,"stepName":"Microbiology Culture Check","role":"DOCTOR","isMandatory":true},{"stepOrder":2,"stepName":"Senior Consultant Counter-Sign","role":"HOD","isMandatory":true}]', 'ACTIVE')
ON CONFLICT (cwf_id) DO NOTHING;

INSERT INTO ihms_ordering.scwf_definition (scwf_id, unit_id, status, added_by, added_datetime, scwf_name, service_type, condition_expr, steps_json, doc_status) VALUES
    (1, 1, TRUE, 1, NOW(), 'High-Value Order (> INR 5000) HOD Sign-off', 'RAD', 'amount > 5000', '[{"stepOrder":1,"stepName":"HOD Cost Approval","role":"HOD","isMandatory":true}]', 'ACTIVE'),
    (2, 1, TRUE, 1, NOW(), 'Critical Stat Lab Escalation',               'LAB', 'priority == STAT', '[{"stepOrder":1,"stepName":"Immediate Sample Accession","role":"LAB_TECH","isMandatory":true}]', 'ACTIVE')
ON CONFLICT (scwf_id) DO NOTHING;

-- ============================================================================
-- 10. DIET & KITCHEN MASTERS (ihms_diet)
-- ============================================================================

INSERT INTO ihms_diet.diet_session_master (id, unit_id, status, added_by, added_datetime, description, from_time, to_time, diet_sequence_number) VALUES
    (1, 1, TRUE, 1, NOW(), 'Early Morning Tea / Milk', TIMESTAMP '2026-01-01 06:30:00', TIMESTAMP '2026-01-01 07:15:00', 1),
    (2, 1, TRUE, 1, NOW(), 'Breakfast',                TIMESTAMP '2026-01-01 08:00:00', TIMESTAMP '2026-01-01 09:30:00', 2),
    (3, 1, TRUE, 1, NOW(), 'Lunch',                    TIMESTAMP '2026-01-01 12:30:00', TIMESTAMP '2026-01-01 14:00:00', 3),
    (4, 1, TRUE, 1, NOW(), 'Evening Snacks',           TIMESTAMP '2026-01-01 16:30:00', TIMESTAMP '2026-01-01 17:30:00', 4),
    (5, 1, TRUE, 1, NOW(), 'Dinner',                   TIMESTAMP '2026-01-01 19:30:00', TIMESTAMP '2026-01-01 21:00:00', 5)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_diet.diet_item_master (id, unit_id, status, added_by, added_datetime, diet_item_type, description, energy, local_unit) VALUES
    (1,  1, TRUE, 1, NOW(), 'GRAIN',     'Wheat Daliya (Porridge)',        180, 'Bowl (200g)'),
    (2,  1, TRUE, 1, NOW(), 'GRAIN',     'Moong Dal Khichdi (Soft)',       240, 'Bowl (250g)'),
    (3,  1, TRUE, 1, NOW(), 'BREAD',     'Whole Wheat Chapati (Phulka)',   160, '2 Pieces'),
    (4,  1, TRUE, 1, NOW(), 'GRAIN',     'Steamed Rice',                   200, 'Bowl (150g)'),
    (5,  1, TRUE, 1, NOW(), 'LENTIL',    'Yellow Moong Dal',               140, 'Katori (150mL)'),
    (6,  1, TRUE, 1, NOW(), 'VEGETABLE', 'Seasonal Boiled/Light Sabzi',    110, 'Katori (150g)'),
    (7,  1, TRUE, 1, NOW(), 'PROTEIN',   'Paneer Bhurji (Low Oil)',        220, 'Katori (100g)'),
    (8,  1, TRUE, 1, NOW(), 'PROTEIN',   'Boiled Egg Whites (2)',          70,  '2 Whites'),
    (9,  1, TRUE, 1, NOW(), 'LIQUID',    'Clear Vegetable Soup',           65,  'Cup (200mL)'),
    (10, 1, TRUE, 1, NOW(), 'DAIRY',     'Skimmed Milk (Warm)',            110, 'Glass (200mL)'),
    (11, 1, TRUE, 1, NOW(), 'DAIRY',     'Fresh Low-Fat Curd (Dahi)',      95,  'Katori (100g)'),
    (12, 1, TRUE, 1, NOW(), 'FRUIT',     'Seasonal Fresh Fruit (Apple/Papaya)', 85, '1 Bowl')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_diet.diet_plan_master (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'DIET-NORM', 'Normal Balanced Adult Diet (1800 kcal)'),
    (2, 1, TRUE, 1, NOW(), 'DIET-DIAB', 'Diabetic Low-GI Sugar-Free Diet (1500 kcal)'),
    (3, 1, TRUE, 1, NOW(), 'DIET-CARD', 'Cardiac Low-Sodium Low-Fat Diet (1600 kcal)'),
    (4, 1, TRUE, 1, NOW(), 'DIET-RENL', 'Renal Low-Potassium Low-Protein Diet (1500 kcal)'),
    (5, 1, TRUE, 1, NOW(), 'DIET-LIQD', 'Clear / Full Liquid Post-Op Diet (900 kcal)'),
    (6, 1, TRUE, 1, NOW(), 'DIET-MATR', 'High-Protein Antenatal / Postnatal Diet (2200 kcal)')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_diet.diet_plan_details (id, unit_id, status, added_by, added_datetime, plan_id, item_id, timing, item_qty, item_unit, item_cal, item_protein) VALUES
    (1, 1, TRUE, 1, NOW(), 1, 1,  2, '1', 'Bowl',   '180', 6.0),
    (2, 1, TRUE, 1, NOW(), 1, 3,  3, '3', 'Pieces', '240', 8.0),
    (3, 1, TRUE, 1, NOW(), 1, 5,  3, '1', 'Katori', '140', 9.0),
    (4, 1, TRUE, 1, NOW(), 1, 2,  5, '1', 'Bowl',   '240', 10.0),
    (5, 1, TRUE, 1, NOW(), 2, 1,  2, '1', 'Bowl',   '180', 6.0),
    (6, 1, TRUE, 1, NOW(), 2, 3,  3, '2', 'Pieces', '160', 6.0),
    (7, 1, TRUE, 1, NOW(), 2, 6,  3, '1', 'Katori', '110', 4.0),
    (8, 1, TRUE, 1, NOW(), 5, 9,  3, '1', 'Cup',    '65',  2.0),
    (9, 1, TRUE, 1, NOW(), 5, 10, 5, '1', 'Glass',  '110', 7.0),
    (10,1, TRUE, 1, NOW(), 6, 7,  3, '1', 'Katori', '220', 14.0)
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 11. BLOOD BANK DONORS, STOCK BAGS & COMPONENTS (ihms_bloodbank)
-- ============================================================================

INSERT INTO ihms_bloodbank.t_blooddonor (donor_id, unit_id, status, added_by, added_datetime, name, blood_group, donation_status, last_action_at) VALUES
    (1, 1, TRUE, 1, NOW(), 'Rohit Sharma (Voluntary)',     'O+',  2, NOW() - INTERVAL '3 days'),
    (2, 1, TRUE, 1, NOW(), 'Ankita Jain (Voluntary)',      'A+',  2, NOW() - INTERVAL '4 days'),
    (3, 1, TRUE, 1, NOW(), 'Mahesh Choudhary (Voluntary)', 'B+',  2, NOW() - INTERVAL '2 days'),
    (4, 1, TRUE, 1, NOW(), 'Nidhi Rathore (Voluntary)',    'AB+', 2, NOW() - INTERVAL '5 days'),
    (5, 1, TRUE, 1, NOW(), 'Gaurav Meena (Voluntary)',     'O-',  2, NOW() - INTERVAL '2 days'),
    (6, 1, TRUE, 1, NOW(), 'Pooja Verma (Voluntary)',      'A-',  2, NOW() - INTERVAL '6 days'),
    (7, 1, TRUE, 1, NOW(), 'Siddharth Joshi (Voluntary)',  'B-',  2, NOW() - INTERVAL '3 days'),
    (8, 1, TRUE, 1, NOW(), 'Kiran Kumawat (Voluntary)',    'AB-', 2, NOW() - INTERVAL '4 days')
ON CONFLICT (donor_id) DO NOTHING;

INSERT INTO ihms_bloodbank.t_bloodbag (
    bag_id, unit_id, status, added_by, added_datetime, donor_id, blood_group, volume_ml,
    collected_at, expirydate, "crosSMatched", isbagexpired, issued
) VALUES
    (1,  1, TRUE, 1, NOW(), 1, 'O+',  350, NOW() - INTERVAL '3 days', CURRENT_DATE + 32, FALSE, FALSE, FALSE),
    (2,  1, TRUE, 1, NOW(), 1, 'O+',  350, NOW() - INTERVAL '2 days', CURRENT_DATE + 33, FALSE, FALSE, FALSE),
    (3,  1, TRUE, 1, NOW(), 2, 'A+',  350, NOW() - INTERVAL '4 days', CURRENT_DATE + 31, FALSE, FALSE, FALSE),
    (4,  1, TRUE, 1, NOW(), 2, 'A+',  350, NOW() - INTERVAL '1 day',  CURRENT_DATE + 34, FALSE, FALSE, FALSE),
    (5,  1, TRUE, 1, NOW(), 3, 'B+',  350, NOW() - INTERVAL '2 days', CURRENT_DATE + 33, FALSE, FALSE, FALSE),
    (6,  1, TRUE, 1, NOW(), 3, 'B+',  350, NOW() - INTERVAL '5 days', CURRENT_DATE + 30, FALSE, FALSE, FALSE),
    (7,  1, TRUE, 1, NOW(), 4, 'AB+', 350, NOW() - INTERVAL '5 days', CURRENT_DATE + 30, FALSE, FALSE, FALSE),
    (8,  1, TRUE, 1, NOW(), 5, 'O-',  350, NOW() - INTERVAL '2 days', CURRENT_DATE + 33, FALSE, FALSE, FALSE),
    (9,  1, TRUE, 1, NOW(), 5, 'O-',  350, NOW() - INTERVAL '1 day',  CURRENT_DATE + 34, FALSE, FALSE, FALSE),
    (10, 1, TRUE, 1, NOW(), 6, 'A-',  350, NOW() - INTERVAL '6 days', CURRENT_DATE + 29, FALSE, FALSE, FALSE),
    (11, 1, TRUE, 1, NOW(), 7, 'B-',  350, NOW() - INTERVAL '3 days', CURRENT_DATE + 32, FALSE, FALSE, FALSE),
    (12, 1, TRUE, 1, NOW(), 8, 'AB-', 350, NOW() - INTERVAL '4 days', CURRENT_DATE + 31, FALSE, FALSE, FALSE)
ON CONFLICT (bag_id) DO NOTHING;

INSERT INTO ihms_bloodbank.t_bloodcomponent (component_id, bag_id, type, volume_ml)
SELECT b.bag_id, b.bag_id, 'PRBC', 250 FROM ihms_bloodbank.t_bloodbag b WHERE b.bag_id BETWEEN 1 AND 12
ON CONFLICT (component_id) DO NOTHING;

INSERT INTO ihms_bloodbank.t_bloodcomponent (component_id, bag_id, type, volume_ml)
SELECT 100 + b.bag_id, b.bag_id, 'FFP', 180 FROM ihms_bloodbank.t_bloodbag b WHERE b.bag_id BETWEEN 1 AND 6
ON CONFLICT (component_id) DO NOTHING;

-- ============================================================================
-- 12. CSSD STERILE KITS (ihms_cssd)
-- ============================================================================

INSERT INTO ihms_cssd.t_kit (kit_id, added_by, added_datetime, kit_code, procedure_type, status, sterilized_at, expiry_days) VALUES
    (1, 1, NOW(), 'KIT-DRS-01', 'Minor Wound Dressing',      3, NOW() - INTERVAL '1 day', 14),
    (2, 1, NOW(), 'KIT-SUT-01', 'Emergency Suturing Set',    3, NOW() - INTERVAL '1 day', 14),
    (3, 1, NOW(), 'KIT-LAP-01', 'Major Laparotomy Set',      3, NOW() - INTERVAL '2 days', 14),
    (4, 1, NOW(), 'KIT-LSC-01', 'LSCS / Delivery OT Set',    3, NOW() - INTERVAL '1 day', 14),
    (5, 1, NOW(), 'KIT-ORT-01', 'Orthopaedic Fixation Set',  3, NOW() - INTERVAL '2 days', 14),
    (6, 1, NOW(), 'KIT-CVC-01', 'Central Line Insertion Set',3, NOW() - INTERVAL '1 day', 14),
    (7, 1, NOW(), 'KIT-LP-01',  'Lumbar Puncture Tray',      1, NULL, 14),
    (8, 1, NOW(), 'KIT-ENT-01', 'ENT Minor Procedure Set',   3, NOW() - INTERVAL '1 day', 14)
ON CONFLICT (kit_id) DO NOTHING;

INSERT INTO ihms_cssd.t_kit_item (kit_id, item_id, qty, added_by, added_datetime) VALUES
    (1, 24, 2, 1, NOW()), (1, 26, 4, 1, NOW()),
    (2, 24, 2, 1, NOW()), (2, 25, 2, 1, NOW()), (2, 26, 3, 1, NOW()),
    (3, 24, 4, 1, NOW()), (3, 25, 4, 1, NOW()), (3, 26, 10, 1, NOW()),
    (4, 24, 4, 1, NOW()), (4, 25, 3, 1, NOW()), (4, 26, 8, 1, NOW())
ON CONFLICT (kit_id, item_id) DO NOTHING;

-- ============================================================================
-- 13. BIOMEDICAL EQUIPMENT MASTERS & ASSET REGISTRY (ihms_equipment)
-- ============================================================================

INSERT INTO ihms_equipment.amc_agent_master (id, unit_id, status, added_by, added_datetime, code, name, contact_person, contact_number, email_id, city, state, country) VALUES
    (1, 1, TRUE, 1, NOW(), 'AMC-GE',   'GE HealthCare India AMC Services',  'Raghavendra Singh', '9829033001', 'amc.jaipur@gehealthcare.com', 'Jaipur', 'Rajasthan', 'India'),
    (2, 1, TRUE, 1, NOW(), 'AMC-PHIL', 'Philips Healthcare Biomedical AMC', 'Vikas Sharma',      '9829033002', 'service.raj@philips.com',     'Jaipur', 'Rajasthan', 'India'),
    (3, 1, TRUE, 1, NOW(), 'AMC-DRAG', 'Drager Medical India CMC',          'Hemant Goyal',      '9829033003', 'cmc.north@draeger.com',       'Jaipur', 'Rajasthan', 'India')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.service_agent_master (id, unit_id, status, added_by, added_datetime, code, name, designation, mobile_no, email_id) VALUES
    (1, 1, TRUE, 1, NOW(), 'ENG-01', 'Er. Naveen Pareek',  'Senior Biomedical Engineer', '9829033101', 'naveen.biomed@smshospital.in'),
    (2, 1, TRUE, 1, NOW(), 'ENG-02', 'Er. Shilpa Rathore', 'Biomedical Engineer (ICU)',  '9829033102', 'shilpa.biomed@smshospital.in'),
    (3, 1, TRUE, 1, NOW(), 'ENG-03', 'Er. Kuldeep Saini',  'Imaging Service Technician', '9829033103', 'kuldeep.biomed@smshospital.in')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.insurance_agent_master (id, unit_id, status, added_by, added_datetime, code, name, contact_person, contact_number, city, state, country) VALUES
    (1, 1, TRUE, 1, NOW(), 'INS-NIA', 'New India Assurance — Equipment Policy', 'Dinesh Mathur', '0141-2374100', 'Jaipur', 'Rajasthan', 'India'),
    (2, 1, TRUE, 1, NOW(), 'INS-UIIC','United India Insurance — Medical Assets', 'Sunil Sharma',  '0141-2378200', 'Jaipur', 'Rajasthan', 'India')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.complaint_category_master (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'CAT-PWR',  'Power Supply / Battery Failure'),
    (2, 1, TRUE, 1, NOW(), 'CAT-CAL',  'Calibration Drift / Sensor Error'),
    (3, 1, TRUE, 1, NOW(), 'CAT-MECH', 'Mechanical / Tubing / Valve Fault'),
    (4, 1, TRUE, 1, NOW(), 'CAT-SW',   'Software / Display / Interface Issue'),
    (5, 1, TRUE, 1, NOW(), 'CAT-ACC',  'Probe / Cable / Accessory Damage')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.complaint_type_master (id, unit_id, status, added_by, added_datetime, code, description, expected_resolution_hours, period) VALUES
    (1, 1, TRUE, 1, NOW(), 'TYP-CRIT', 'Life-Support Critical Breakdown (ICU/OT)', 2,  'HOURS'),
    (2, 1, TRUE, 1, NOW(), 'TYP-HIGH', 'Diagnostic Imaging / Lab Downtime',        8,  'HOURS'),
    (3, 1, TRUE, 1, NOW(), 'TYP-NORM', 'General Ward Equipment Issue',             24, 'HOURS'),
    (4, 1, TRUE, 1, NOW(), 'TYP-PM',   'Scheduled Preventive Maintenance',         48, 'HOURS')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.compliance_master (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'CMP-AERB', 'AERB Radiation Safety License (X-Ray/CT)'),
    (2, 1, TRUE, 1, NOW(), 'CMP-NABH', 'NABH Biomedical Calibration Certificate'),
    (3, 1, TRUE, 1, NOW(), 'CMP-PCPNDT','PCPNDT Ultrasound Registration'),
    (4, 1, TRUE, 1, NOW(), 'CMP-ISO',  'ISO 13485 Electrical Safety Compliance')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.electrical_checklist_master (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'ELC-01', 'Mains Power Cord & Plug Integrity'),
    (2, 1, TRUE, 1, NOW(), 'ELC-02', 'Earth Leakage Current (< 500 uA)'),
    (3, 1, TRUE, 1, NOW(), 'ELC-03', 'UPS / Internal Battery Backup Test'),
    (4, 1, TRUE, 1, NOW(), 'ELC-04', 'Protective Ground Impedance (< 0.2 Ohm)'),
    (5, 1, TRUE, 1, NOW(), 'ELC-05', 'Fuse Rating & Isolation Check')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.functional_checklist_master (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'FNC-01', 'Self-Test & Boot Diagnostics Pass'),
    (2, 1, TRUE, 1, NOW(), 'FNC-02', 'Audio & Visual Alarm Threshold Verification'),
    (3, 1, TRUE, 1, NOW(), 'FNC-03', 'Sensor / Transducer Calibration Accuracy'),
    (4, 1, TRUE, 1, NOW(), 'FNC-04', 'Display Readability & Touch/Key Controls'),
    (5, 1, TRUE, 1, NOW(), 'FNC-05', 'Filters, Tubing & Accessories Cleanliness')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_equipment.equipment (
    id, unit_id, status, added_by, added_datetime, item_id, accession_no, serial_no,
    model, make, purchase_date, installation_date, warranty_expiry, working_status,
    department_id, store_id, location, cost, supplier_id, custodian_name
) VALUES
    (1,  1, TRUE, 1, NOW(), 29, 'EQP-ICU-001', 'DRG-V500-2601', 'Evita V500 ICU Ventilator',     'Drager',        NOW() - INTERVAL '300 days', NOW() - INTERVAL '290 days', NOW() + INTERVAL '700 days', 1, 14, 6, 'MICU Bed 1',            1450000.00, 5, 'Sister Sunita'),
    (2,  1, TRUE, 1, NOW(), 29, 'EQP-ICU-002', 'PHL-MX550-2602','IntelliVue MX550 Monitor',      'Philips',       NOW() - INTERVAL '250 days', NOW() - INTERVAL '240 days', NOW() + INTERVAL '800 days', 1, 14, 6, 'MICU Bed 2',             380000.00, 5, 'Sister Sunita'),
    (3,  1, TRUE, 1, NOW(), 29, 'EQP-EMG-003', 'PHL-DFM-2603',  'HeartStart DFM100 Defibrillator','Philips',      NOW() - INTERVAL '200 days', NOW() - INTERVAL '195 days', NOW() + INTERVAL '900 days', 1, 13, 6, 'Emergency Resus Bay',    420000.00, 5, 'Dr. Harish Chauhan'),
    (4,  1, TRUE, 1, NOW(), 30, 'EQP-RAD-004', 'GE-CT64-2604',  'Revolution EVO 64-Slice CT',    'GE HealthCare', NOW() - INTERVAL '400 days', NOW() - INTERVAL '380 days', NOW() + INTERVAL '1100 days',1, 15, 6, 'CT Suite Ground Floor', 28500000.00, 5, 'Dr. Anjali Verma'),
    (5,  1, TRUE, 1, NOW(), 30, 'EQP-RAD-005', 'GE-LOGIQ-2605', 'LOGIQ P9 Ultrasound System',    'GE HealthCare', NOW() - INTERVAL '180 days', NOW() - INTERVAL '170 days', NOW() + INTERVAL '900 days', 1, 15, 6, 'USG Room 1',            2400000.00, 5, 'Dr. Anjali Verma'),
    (6,  1, TRUE, 1, NOW(), 30, 'EQP-RAD-006', 'SIE-DRX-2606',  'MULTIX Impact Digital X-Ray',   'Siemens',       NOW() - INTERVAL '320 days', NOW() - INTERVAL '310 days', NOW() + INTERVAL '750 days', 1, 15, 6, 'X-Ray Room 1',          3600000.00, 5, 'Dr. Anjali Verma'),
    (7,  1, TRUE, 1, NOW(), 30, 'EQP-OT-007',  'DRG-FAB-2607',  'Fabius Plus Anaesthesia Station','Drager',       NOW() - INTERVAL '210 days', NOW() - INTERVAL '200 days', NOW() + INTERVAL '850 days', 1, 14, 6, 'Major OT-1',            1950000.00, 5, 'Dr. Sanjay Purohit'),
    (8,  1, TRUE, 1, NOW(), 29, 'EQP-NEP-008', 'FRE-4008-2608', '4008S Haemodialysis Machine',   'Fresenius',     NOW() - INTERVAL '260 days', NOW() - INTERVAL '250 days', NOW() + INTERVAL '800 days', 1, 11, 6, 'Dialysis Unit Bay 1',    980000.00, 5, 'Dr. Alok Mathur'),
    (9,  1, TRUE, 1, NOW(), 30, 'EQP-CSS-009', 'GET-HS66-2609', 'HS66 Steam Autoclave Sterilizer','Getinge',      NOW() - INTERVAL '350 days', NOW() - INTERVAL '340 days', NOW() + INTERVAL '720 days', 1, 2,  6, 'CSSD Sterilization Hall',2600000.00, 5, 'CSSD Supervisor'),
    (10, 1, TRUE, 1, NOW(), 29, 'EQP-ICU-010', 'BBR-INF-2610',  'Infusomat Space Infusion Pump', 'B. Braun',      NOW() - INTERVAL '120 days', NOW() - INTERVAL '115 days', NOW() + INTERVAL '950 days', 1, 14, 6, 'SICU Bed 1',              95000.00, 5, 'Sister Kavita')
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 14. TRANSPORT, AMBULANCES & DRIVERS (ihms_transport)
-- ============================================================================

INSERT INTO ihms_transport.ambulance_type (id, unit_id, status, added_by, added_datetime, description, is_for_patient) VALUES
    (1, 1, TRUE, 1, NOW(), 'Basic Life Support (BLS) Ambulance',    TRUE),
    (2, 1, TRUE, 1, NOW(), 'Advanced Life Support (ALS / Cardiac)', TRUE),
    (3, 1, TRUE, 1, NOW(), 'Neonatal / NICU Transport Ambulance',   TRUE),
    (4, 1, TRUE, 1, NOW(), 'Mortuary / Hearse Van',                 FALSE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_transport.vehicle_request_type (id, unit_id, status, added_by, added_datetime, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'Emergency Patient Pickup (108)'),
    (2, 1, TRUE, 1, NOW(), 'Inter-Hospital Referral Transfer'),
    (3, 1, TRUE, 1, NOW(), 'Patient Discharge Drop (Janani Express / 104)'),
    (4, 1, TRUE, 1, NOW(), 'Blood / Sample / Medical Supply Transport')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_transport.driver (id, unit_id, status, added_by, added_datetime, first_name, mobile_no, driving_lic_no, is_available, license_type, driver_experience) VALUES
    (1, 1, TRUE, 1, NOW(), 'Ramlal Gurjar',    9829044001, 'RJ14-2016-004512', TRUE, 'HMV', 10),
    (2, 1, TRUE, 1, NOW(), 'Suresh Yadav',     9829044002, 'RJ14-2017-008821', TRUE, 'HMV', 8),
    (3, 1, TRUE, 1, NOW(), 'Bhanwar Singh',    9829044003, 'RJ14-2015-002190', TRUE, 'HMV', 12),
    (4, 1, TRUE, 1, NOW(), 'Mukesh Meena',     9829044004, 'RJ14-2018-011432', TRUE, 'LMV', 7),
    (5, 1, TRUE, 1, NOW(), 'Dharmendra Saini', 9829044005, 'RJ14-2019-015678', TRUE, 'HMV', 6),
    (6, 1, TRUE, 1, NOW(), 'Omprakash Sharma', 9829044006, 'RJ14-2014-001122', TRUE, 'HMV', 14)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_transport.vehicle (
    id, unit_id, status, added_by, added_datetime, vehicle_name, vehicle_make, vehicle_type,
    vehicle_no, vehicle_location, is_available, fare_per_km, is_108
) VALUES
    (1, 1, TRUE, 1, NOW(), 'ALS Cardiac Ambulance 01',   'Force Traveller', 'ALS',      'RJ14-PA-1081', 'Trauma Bay 1', TRUE, 25.00, TRUE),
    (2, 1, TRUE, 1, NOW(), 'ALS Cardiac Ambulance 02',   'Force Traveller', 'ALS',      'RJ14-PA-1082', 'Trauma Bay 2', TRUE, 25.00, TRUE),
    (3, 1, TRUE, 1, NOW(), 'BLS Ambulance 03',           'Tata Winger',     'BLS',      'RJ14-PA-1083', 'OPD Gate 1',   TRUE, 15.00, TRUE),
    (4, 1, TRUE, 1, NOW(), 'BLS Janani Express 04',      'Mahindra Bolero', 'BLS',      'RJ14-PA-1044', 'MCH Wing',     TRUE, 12.00, FALSE),
    (5, 1, TRUE, 1, NOW(), 'Neonatal NICU Ambulance 05', 'Force Traveller', 'NEONATAL', 'RJ14-PA-1085', 'NICU Bay',     TRUE, 30.00, TRUE),
    (6, 1, TRUE, 1, NOW(), 'Mortuary Van 06',            'Tata Winger',     'MORTUARY', 'RJ14-PA-1099', 'Mortuary Gate',TRUE, 10.00, FALSE)
ON CONFLICT (id) DO NOTHING;

-- ============================================================================
-- 15. BIO-MEDICAL WASTE, GRIEVANCE, RMRS ACCOUNTING, GOVT/EJS & IAM
-- ============================================================================

-- CPCB BMW Management Rules 2016 standard 4 colour-coded categories
INSERT INTO ihms_waste.waste_bag_master (id, unit_id, status, added_by, added_datetime, code, name, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'BMW-YELLOW', 'Yellow Bag (Infectious & Anatomical)', 'Human/animal anatomical waste, soiled cotton/dressings, expired medicines, lab cultures'),
    (2, 1, TRUE, 1, NOW(), 'BMW-RED',    'Red Bag (Contaminated Recyclables)',   'Tubing, IV sets, catheters, syringes without needles, vacutainers, gloves'),
    (3, 1, TRUE, 1, NOW(), 'BMW-WHITE',  'White Translucent (Sharps Container)', 'Needles, scalpels, blades, sharp metal objects — puncture-proof container'),
    (4, 1, TRUE, 1, NOW(), 'BMW-BLUE',   'Blue Cardboard Box (Glassware)',       'Broken/discarded glass vials, ampoules, metallic body implants')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_grievance.grievance_category (id, unit_id, status, added_by, added_datetime, code, description, is_citizen) VALUES
    (1, 1, TRUE, 1, NOW(), 'GRV-CLIN',  'Clinical Care & Treatment Delay',       TRUE),
    (2, 1, TRUE, 1, NOW(), 'GRV-PHAR',  'Medicine Unavailability / Pharmacy',    TRUE),
    (3, 1, TRUE, 1, NOW(), 'GRV-BILL',  'Billing / Chiranjeevi Cashless Dispute',TRUE),
    (4, 1, TRUE, 1, NOW(), 'GRV-CLEAN', 'Sanitation, Linen & Housekeeping',      TRUE),
    (5, 1, TRUE, 1, NOW(), 'GRV-STAFF', 'Staff Conduct & Communication',         TRUE),
    (6, 1, TRUE, 1, NOW(), 'GRV-INFRA', 'Facility Infrastructure & Equipment',   FALSE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_grievance.grievance_sub_category (id, unit_id, status, added_by, added_datetime, category_id, code, description) VALUES
    (1,  1, TRUE, 1, NOW(), 1, 'SUB-OPD',  'Long OPD Waiting Time'),
    (2,  1, TRUE, 1, NOW(), 1, 'SUB-EMG',  'Emergency Triage Delay'),
    (3,  1, TRUE, 1, NOW(), 2, 'SUB-MNDY', 'Free Essential Drug Out of Stock'),
    (4,  1, TRUE, 1, NOW(), 2, 'SUB-QPHR', 'Pharmacy Counter Queue Congestion'),
    (5,  1, TRUE, 1, NOW(), 3, 'SUB-CHIR', 'Chiranjeevi / RGHS Package Denial'),
    (6,  1, TRUE, 1, NOW(), 3, 'SUB-REF',  'Advance Refund Delay'),
    (7,  1, TRUE, 1, NOW(), 4, 'SUB-WARD', 'Ward Hygiene / Restroom Cleaning'),
    (8,  1, TRUE, 1, NOW(), 4, 'SUB-LIN',  'Bed Linen Replacement'),
    (9,  1, TRUE, 1, NOW(), 5, 'SUB-BEH',  'Helpdesk / Reception Conduct'),
    (10, 1, TRUE, 1, NOW(), 6, 'SUB-LIFT', 'Lift / AC / Water Cooler Breakdown')
ON CONFLICT (id) DO NOTHING;

INSERT INTO ihms_grievance.grievance_severity (id, unit_id, status, added_by, added_datetime, code, description) VALUES
    (1, 1, TRUE, 1, NOW(), 'SEV-CRIT', 'Critical (SLA 2 hrs — Life/Safety)'),
    (2, 1, TRUE, 1, NOW(), 'SEV-HIGH', 'High (SLA 12 hrs — Clinical/Cashless)'),
    (3, 1, TRUE, 1, NOW(), 'SEV-MED',  'Medium (SLA 48 hrs — Operational)'),
    (4, 1, TRUE, 1, NOW(), 'SEV-LOW',  'Low (SLA 72 hrs — General Feedback)')
ON CONFLICT (id) DO NOTHING;

-- RMRS (Rajasthan Medicare Relief Society) Accounting Masters
INSERT INTO ihms_rmrs.t_head_master (head_id, head_code, head_name, is_active, unit_id, status, added_by, added_datetime) VALUES
    (1, 'HD-OPD',  'OPD Registration & User Charges',      TRUE, 1, TRUE, 1, NOW()),
    (2, 'HD-DIAG', 'Pathology & Radiology User Charges',   TRUE, 1, TRUE, 1, NOW()),
    (3, 'HD-IPD',  'IPD Private Ward & Cottage Charges',   TRUE, 1, TRUE, 1, NOW()),
    (4, 'HD-CLM',  'Chiranjeevi / RGHS Claim Receipts',    TRUE, 1, TRUE, 1, NOW()),
    (5, 'HD-EXP',  'Hospital Maintenance & Consumables',   TRUE, 1, TRUE, 1, NOW()),
    (6, 'HD-WELF', 'Indigent Patient Welfare & Relief',    TRUE, 1, TRUE, 1, NOW())
ON CONFLICT (head_id) DO NOTHING;

INSERT INTO ihms_rmrs.t_authority_master (authority_id, authority_code, authority_name, head_id, unit_id, status, added_by, added_datetime) VALUES
    (1, 'AUTH-MS',  'Medical Superintendent (RMRS Secretary)', 1, 1, TRUE, 1, NOW()),
    (2, 'AUTH-PRC', 'Principal & Controller (RMRS Chairman)',  4, 1, TRUE, 1, NOW()),
    (3, 'AUTH-AO',  'Senior Accounts Officer (RMRS Finance)',  5, 1, TRUE, 1, NOW()),
    (4, 'AUTH-DM',  'District Collector (RMRS Patron)',        6, 1, TRUE, 1, NOW())
ON CONFLICT (authority_id) DO NOTHING;

INSERT INTO ihms_rmrs.t_ledger_master (ledger_id, ledger_code, ledger_name, head_id, unit_id, status, added_by, added_datetime) VALUES
    (1, 'LDG-CASH',  'RMRS Cash-in-Hand Counter Ledger',      1, 1, TRUE, 1, NOW()),
    (2, 'LDG-SBI',   'SBI Main RMRS Current Account',         1, 1, TRUE, 1, NOW()),
    (3, 'LDG-DIAG',  'Diagnostics Collection Ledger',         2, 1, TRUE, 1, NOW()),
    (4, 'LDG-COTT',  'Private Cottage & Deluxe Bed Ledger',   3, 1, TRUE, 1, NOW()),
    (5, 'LDG-CHIR',  'MAA / Chiranjeevi Claim Settlement A/c',4, 1, TRUE, 1, NOW()),
    (6, 'LDG-RGHS',  'RGHS Reimbursement Ledger',             4, 1, TRUE, 1, NOW()),
    (7, 'LDG-MAINT', 'Equipment AMC & Civil Maintenance A/c', 5, 1, TRUE, 1, NOW()),
    (8, 'LDG-POOR',  'Poor Patient Free Assistance Fund',     6, 1, TRUE, 1, NOW())
ON CONFLICT (ledger_id) DO NOTHING;

-- Govt / EJS (ASHA Sahyogini) Masters
INSERT INTO ihms_govt.t_incentive_rate (indicator_code, rate) VALUES
    ('JSY_RURAL_DELIVERY', 600.00),
    ('JSY_URBAN_DELIVERY', 400.00),
    ('FULL_IMMUNIZATION',  250.00),
    ('ANC_4_VISITS',       300.00),
    ('TB_DOTS_COMPLETE',   1000.00),
    ('HBNC_6_VISITS',      250.00),
    ('FP_PPIUCD',          300.00),
    ('NCD_SCREEN_30PLUS',  100.00)
ON CONFLICT (indicator_code) DO NOTHING;

INSERT INTO ihms_govt.t_ejs_supervisor (supervisor_id, added_by, added_datetime, code, name) VALUES
    (1, 1, NOW(), 'SUP-JAI-01', 'Smt. Rekha Sharma (PHC Sanganer)'),
    (2, 1, NOW(), 'SUP-JAI-02', 'Smt. Meera Choudhary (CHC Amer)'),
    (3, 1, NOW(), 'SUP-JAI-03', 'Smt. Geeta Meena (PHC Bassi)')
ON CONFLICT (supervisor_id) DO NOTHING;

INSERT INTO ihms_govt.t_ejs_asha (asha_id, added_by, added_datetime, asha_code, name, supervisor_id) VALUES
    (1, 1, NOW(), 'ASHA-JAI-001', 'Smt. Kamla Devi',     1),
    (2, 1, NOW(), 'ASHA-JAI-002', 'Smt. Savitri Sharma', 1),
    (3, 1, NOW(), 'ASHA-JAI-003', 'Smt. Santosh Kanwar', 2),
    (4, 1, NOW(), 'ASHA-JAI-004', 'Smt. Vimla Kumawat',  2),
    (5, 1, NOW(), 'ASHA-JAI-005', 'Smt. Pushpa Saini',   3),
    (6, 1, NOW(), 'ASHA-JAI-006', 'Smt. Manju Prajapat', 3)
ON CONFLICT (asha_id) DO NOTHING;

INSERT INTO ihms_govt.t_ejs_geography (id, asha_id, asha_name, state, district, block, village, sub_center, total_population, target_couples, pregnant_women, children_under5, households, eligible_couples, is_active) VALUES
    (1, 1, 'Smt. Kamla Devi',     'Rajasthan', 'Jaipur', 'Sanganer', 'Vatika',      'SC Vatika',      2450, 410, 48, 220, 490, 410, TRUE),
    (2, 2, 'Smt. Savitri Sharma', 'Rajasthan', 'Jaipur', 'Sanganer', 'Muhana',      'SC Muhana',      3120, 520, 62, 295, 625, 520, TRUE),
    (3, 3, 'Smt. Santosh Kanwar', 'Rajasthan', 'Jaipur', 'Amer',     'Kukas',       'SC Kukas',       2880, 475, 54, 260, 575, 475, TRUE),
    (4, 5, 'Smt. Pushpa Saini',   'Rajasthan', 'Jaipur', 'Bassi',    'Kanota',      'SC Kanota',      2640, 430, 51, 240, 530, 430, TRUE)
ON CONFLICT (id) DO NOTHING;

-- IAM Clinical & Operational Roles + Notification Templates
INSERT INTO ihms_iam.t_userrolemaster (unit_id, code, description, status, added_by, added_datetime) VALUES
    (1, 'superadmin',        'Platform Super Administrator',      TRUE, 1, NOW()),
    (1, 'doctor',            'Consulting Physician / Surgeon',    TRUE, 1, NOW()),
    (1, 'nurse',             'Ward & ICU Nursing Officer',        TRUE, 1, NOW()),
    (1, 'pharmacist',        'Dispensing & Store Pharmacist',     TRUE, 1, NOW()),
    (1, 'lab_tech',          'Pathology Lab Technician',          TRUE, 1, NOW()),
    (1, 'radiologist',       'Radiologist & Imaging Technologist',TRUE, 1, NOW()),
    (1, 'billing_clerk',     'Billing, Cash & RCM Operator',      TRUE, 1, NOW()),
    (1, 'receptionist',      'OPD Registration & Queue Desk',     TRUE, 1, NOW()),
    (1, 'store_manager',     'Central Store & Procurement Lead',  TRUE, 1, NOW()),
    (1, 'blood_bank_officer','Blood Centre Medical Officer',      TRUE, 1, NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO ihms_iam.t_notification_template (code, channel, subject, body, sms_text, is_variable, status, added_by, added_datetime) VALUES
    ('IHMS_APPT_CONFIRM', 'SMS',      'Appointment Confirmed',   'Dear {{patientName}}, your OPD appointment with {{doctorName}} is confirmed for {{date}} Token {{token}}.', 'iHMS: Appt confirmed with {{doctorName}} on {{date}}, Token {{token}}.', TRUE, TRUE, 1, NOW()),
    ('IHMS_LAB_READY',    'WHATSAPP', 'Lab Report Ready',        'Dear {{patientName}}, your {{testName}} report is ready. Download from iHMS Patient Portal.',              'iHMS: Your {{testName}} report is ready at Central Lab.', TRUE, TRUE, 1, NOW()),
    ('IHMS_IPD_ADMIT',    'SMS',      'IPD Admission Confirmed', 'Patient {{patientName}} admitted to {{wardName}} Bed {{bedNo}} (IPD {{ipdNo}}).',                           'iHMS: Admitted to {{wardName}} Bed {{bedNo}} (IPD {{ipdNo}}).', TRUE, TRUE, 1, NOW()),
    ('IHMS_BILL_RCPT',    'SMS',      'Payment Receipt',         'Received INR {{amount}} against Bill {{billNo}} (Receipt {{receiptNo}}).',                                    'iHMS: Received INR {{amount}} for Bill {{billNo}}.', TRUE, TRUE, 1, NOW()),
    ('IHMS_CRIT_LAB',     'SMS',      'CRITICAL Lab Value Alert','URGENT: Critical value {{parameter}}={{value}} for patient {{patientName}} ({{mrn}}).',                     'URGENT iHMS: Critical {{parameter}}={{value}} for {{patientName}}.', TRUE, TRUE, 1, NOW()),
    ('IHMS_DISCH_READY',  'WHATSAPP', 'Discharge Summary Ready', 'Dear {{patientName}}, your discharge summary for IPD {{ipdNo}} is ready and linked to ABHA.',               'iHMS: Discharge summary ready for IPD {{ipdNo}}.', TRUE, TRUE, 1, NOW())
ON CONFLICT (code) DO NOTHING;

-- Wave 2/3 additional tables (ensure created cleanly on dev DB if Flyway is disabled)
CREATE TABLE IF NOT EXISTS ihms_adt.t_bed_auto_charge_log (
    log_id BIGINT NOT NULL PRIMARY KEY, admission_id BIGINT NOT NULL, patient_id BIGINT NOT NULL,
    bed_id BIGINT, ward_id BIGINT, charge_date DATE NOT NULL, amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED', posted_at TIMESTAMP(3) DEFAULT NOW(),
    CONSTRAINT uq_bed_auto_charge_adm_date UNIQUE (admission_id, charge_date)
);
CREATE SEQUENCE IF NOT EXISTS ihms_adt.t_bed_auto_charge_log_seq START WITH 1;

CREATE TABLE IF NOT EXISTS ihms_cssd.t_cssd_indent (
    indent_id BIGINT NOT NULL PRIMARY KEY, indent_no VARCHAR(40) NOT NULL UNIQUE,
    ward_id BIGINT NOT NULL, kit_id BIGINT NOT NULL, requested_qty INTEGER NOT NULL DEFAULT 1,
    issued_qty INTEGER NOT NULL DEFAULT 0, doc_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    remarks VARCHAR(500), added_by BIGINT, added_datetime TIMESTAMP(3) DEFAULT NOW(), updated_datetime TIMESTAMP(3) DEFAULT NOW()
);
CREATE SEQUENCE IF NOT EXISTS ihms_cssd.t_cssd_indent_seq START WITH 1;

-- ============================================================================
-- 16. ADVANCE SEQUENCES SAFELY PAST SEEDED PRIMARY KEYS
-- ============================================================================

DO $$
DECLARE
    rec RECORD;
    max_id BIGINT;
BEGIN
    FOR rec IN SELECT * FROM (VALUES
        ('ihms_master', 'M_UNITMASTER', 'ID', 'ihms_master.m_unitmaster_seq'),
        ('ihms_master', 'M_DEPARTMENTMASTER', 'ID', 'ihms_master.m_departmentmaster_seq'),
        ('ihms_master', 'M_COMPANYMASTER', 'ID', 'ihms_master.m_companymaster_seq'),
        ('ihms_master', 'unit', 'id', 'ihms_master.unit_seq'),
        ('ihms_master', 'unit_config', 'id', 'ihms_master.unit_config_seq'),
        ('ihms_master', 'subunit', 'id', 'ihms_master.subunit_seq'),
        ('ihms_master', 'facility_location', 'id', 'ihms_master.facility_location_seq'),
        ('ihms_master', 'geo_city', 'id', 'ihms_master.geo_city_seq'),
        ('ihms_master', 'specialization', 'id', 'ihms_master.specialization_seq'),
        ('ihms_master', 'doctor_type', 'id', 'ihms_master.doctor_type_seq'),
        ('ihms_master', 'doctor', 'id', 'ihms_master.doctor_seq'),
        ('ihms_master', 'doctor_department', 'id', 'ihms_master.doctor_department_seq'),
        ('ihms_master', 'doctor_unit', 'id', 'ihms_master.doctor_unit_seq'),
        ('ihms_master', 'concession_template', 'id', 'ihms_master.concession_template_seq'),
        ('ihms_master', 'app_config', 'id', 'ihms_master.app_config_seq'),
        ('ihms_master', 'tariff_master', 'id', 'ihms_master.tariff_master_seq'),
        ('ihms_master', 'package_master', 'id', 'ihms_master.package_master_seq'),
        ('ihms_master', 'health_plan_master', 'id', 'ihms_master.health_plan_master_seq'),
        ('ihms_adt', 'm_ward', 'ward_id', 'ihms_adt.m_ward_seq'),
        ('ihms_adt', 'm_bed', 'bed_id', 'ihms_adt.m_bed_seq'),
        ('ihms_adt', 'mortuary_chambers', 'id', 'ihms_adt.mortuary_chamber_seq'),
        ('ihms_appointment', 'doctor_schedule', 'id', 'ihms_appointment.doctor_schedule_seq'),
        ('ihms_queue', 'counter', 'id', 'ihms_queue.counter_seq'),
        ('ihms_ot', 't_ot_room', 'room_id', 'ihms_ot.t_ot_room_seq'),
        ('ihms_item', 'unit_of_measure', 'id', 'ihms_item.unit_of_measure_seq'),
        ('ihms_item', 'storage_type', 'id', 'ihms_item.storage_type_seq'),
        ('ihms_item', 'item_group', 'id', 'ihms_item.item_group_seq'),
        ('ihms_item', 'item_category', 'id', 'ihms_item.item_category_seq'),
        ('ihms_item', 'molecule', 'id', 'ihms_item.molecule_seq'),
        ('ihms_item', 'brand', 'id', 'ihms_item.brand_seq'),
        ('ihms_item', 'supplier', 'id', 'ihms_item.supplier_seq'),
        ('ihms_item', 'store', 'id', 'ihms_item.store_seq'),
        ('ihms_item', 'item', 'id', 'ihms_item.item_seq'),
        ('ihms_item', 'item_batch', 'id', 'ihms_item.item_batch_seq'),
        ('ihms_item', 'item_stock_balance', 'id', 'ihms_item.item_stock_balance_seq'),
        ('ihms_item', 'item_reorder_policy', 'id', 'ihms_item.item_reorder_policy_seq'),
        ('ihms_lab', 't_lab_test_master', 'test_id', 'ihms_lab.t_lab_test_master_seq'),
        ('ihms_lab', 't_machineconfiguration', 'machine_id', 'ihms_lab.t_machineconfiguration_seq'),
        ('ihms_lab', 't_report_print_template', 'template_id', 'ihms_lab.t_report_print_template_seq'),
        ('ihms_rad', 't_rad_study_master', 'item_id', 'ihms_rad.t_rad_study_master_seq'),
        ('ihms_rad', 't_rad_template', 'id', 'ihms_rad.t_rad_template_seq'),
        ('ihms_ordering', 'order_set', 'id', 'ihms_ordering.order_set_seq'),
        ('ihms_ordering', 'cwf_definition', 'cwf_id', 'ihms_ordering.cwf_definition_seq'),
        ('ihms_ordering', 'scwf_definition', 'scwf_id', 'ihms_ordering.scwf_definition_seq'),
        ('ihms_diet', 'diet_session_master', 'id', 'ihms_diet.diet_session_master_seq'),
        ('ihms_diet', 'diet_item_master', 'id', 'ihms_diet.diet_item_master_seq'),
        ('ihms_diet', 'diet_plan_master', 'id', 'ihms_diet.diet_plan_master_seq'),
        ('ihms_diet', 'diet_plan_details', 'id', 'ihms_diet.diet_plan_details_seq'),
        ('ihms_bloodbank', 't_blooddonor', 'donor_id', 'ihms_bloodbank.t_blooddonor_seq'),
        ('ihms_bloodbank', 't_bloodbag', 'bag_id', 'ihms_bloodbank.t_bloodbag_seq'),
        ('ihms_bloodbank', 't_bloodcomponent', 'component_id', 'ihms_bloodbank.t_bloodcomponent_seq'),
        ('ihms_cssd', 't_kit', 'kit_id', 'ihms_cssd.t_kit_seq'),
        ('ihms_equipment', 'amc_agent_master', 'id', 'ihms_equipment.amc_agent_master_seq'),
        ('ihms_equipment', 'service_agent_master', 'id', 'ihms_equipment.service_agent_master_seq'),
        ('ihms_equipment', 'insurance_agent_master', 'id', 'ihms_equipment.insurance_agent_master_seq'),
        ('ihms_equipment', 'complaint_category_master', 'id', 'ihms_equipment.complaint_category_master_seq'),
        ('ihms_equipment', 'complaint_type_master', 'id', 'ihms_equipment.complaint_type_master_seq'),
        ('ihms_equipment', 'compliance_master', 'id', 'ihms_equipment.compliance_master_seq'),
        ('ihms_equipment', 'electrical_checklist_master', 'id', 'ihms_equipment.electrical_checklist_master_seq'),
        ('ihms_equipment', 'functional_checklist_master', 'id', 'ihms_equipment.functional_checklist_master_seq'),
        ('ihms_equipment', 'equipment', 'id', 'ihms_equipment.equipment_seq'),
        ('ihms_transport', 'ambulance_type', 'id', 'ihms_transport.ambulance_type_seq'),
        ('ihms_transport', 'vehicle_request_type', 'id', 'ihms_transport.vehicle_request_type_seq'),
        ('ihms_transport', 'driver', 'id', 'ihms_transport.driver_seq'),
        ('ihms_transport', 'vehicle', 'id', 'ihms_transport.vehicle_seq'),
        ('ihms_waste', 'waste_bag_master', 'id', 'ihms_waste.waste_bag_master_seq'),
        ('ihms_grievance', 'grievance_category', 'id', 'ihms_grievance.grievance_category_seq'),
        ('ihms_grievance', 'grievance_sub_category', 'id', 'ihms_grievance.grievance_sub_category_seq'),
        ('ihms_grievance', 'grievance_severity', 'id', 'ihms_grievance.grievance_severity_seq'),
        ('ihms_rmrs', 't_head_master', 'head_id', 'ihms_rmrs.t_head_master_seq'),
        ('ihms_rmrs', 't_authority_master', 'authority_id', 'ihms_rmrs.t_authority_master_seq'),
        ('ihms_rmrs', 't_ledger_master', 'ledger_id', 'ihms_rmrs.t_ledger_master_seq'),
        ('ihms_govt', 't_ejs_supervisor', 'supervisor_id', 'ihms_govt.t_ejs_supervisor_seq'),
        ('ihms_govt', 't_ejs_asha', 'asha_id', 'ihms_govt.t_ejs_asha_seq'),
        ('ihms_govt', 't_ejs_geography', 'id', 'ihms_govt.t_ejs_geography_id_seq')
    ) AS t(sch, tbl, col, seq_name)
    LOOP
        IF to_regclass(rec.seq_name) IS NOT NULL THEN
            EXECUTE format('SELECT COALESCE(MAX(%I), 0) FROM %I.%I', rec.col, rec.sch, rec.tbl) INTO max_id;
            EXECUTE format('SELECT setval(%L, GREATEST(%s, 1), true)', rec.seq_name, max_id + 10);
        END IF;
    END LOOP;
END $$;

COMMIT;
