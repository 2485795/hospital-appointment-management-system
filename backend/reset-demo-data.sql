-- ─────────────────────────────────────────────────────────────────
-- HAMS — Reset to a clean, known-good demo state
--
-- Run this when the system is in a confused state from earlier testing.
-- It DELETES every dynamic row (users, profiles, slots, appointments,
-- notifications) but keeps the seeded specialisations.
--
-- After running this, restart hams-auth — the AdminBootstrap will
-- recreate admin@hams.com / Admin@123! with a fresh BCrypt hash.
--
-- USAGE:
--   mysql -u root -p < reset-demo-data.sql
-- ─────────────────────────────────────────────────────────────────

-- 1. Notifications
USE hamsx_notification;
DELETE FROM notification;
ALTER TABLE notification AUTO_INCREMENT = 1;

-- 2. Appointments
USE hamsx_appointment_db;
DELETE FROM appointment;
ALTER TABLE appointment AUTO_INCREMENT = 1;

-- 3. Slots — drop all and reset auto-increment
USE hamsx_doctor_schedule;
DELETE FROM slots;
ALTER TABLE slots AUTO_INCREMENT = 1;

-- 4. Patient profiles, doctor profiles (keep specialisations)
USE hamsx_profile;
DELETE FROM doctor_profiles;
DELETE FROM patient_profiles;
ALTER TABLE doctor_profiles AUTO_INCREMENT = 1;
ALTER TABLE patient_profiles AUTO_INCREMENT = 1;

-- 5. Medical records & documents
USE hamsx;
DELETE FROM MedicalDocuments;
DELETE FROM MedicalHistory;
ALTER TABLE MedicalDocuments AUTO_INCREMENT = 1;
ALTER TABLE MedicalHistory  AUTO_INCREMENT = 1;

-- 6. Users — keep nothing; bootstrap will recreate admin on auth restart
DELETE FROM Users;
ALTER TABLE Users AUTO_INCREMENT = 1;

-- ─────────────────────────────────────────────────────────────────
-- Verification
-- ─────────────────────────────────────────────────────────────────
SELECT 'hamsx.Users'                    AS table_name, COUNT(*) AS rows FROM hamsx.Users
UNION ALL SELECT 'hamsx.MedicalHistory',           COUNT(*) FROM hamsx.MedicalHistory
UNION ALL SELECT 'hamsx_profile.specialisations',  COUNT(*) FROM hamsx_profile.specialisations
UNION ALL SELECT 'hamsx_profile.doctor_profiles',  COUNT(*) FROM hamsx_profile.doctor_profiles
UNION ALL SELECT 'hamsx_profile.patient_profiles', COUNT(*) FROM hamsx_profile.patient_profiles
UNION ALL SELECT 'hamsx_doctor_schedule.slots',    COUNT(*) FROM hamsx_doctor_schedule.slots
UNION ALL SELECT 'hamsx_appointment_db.appointment', COUNT(*) FROM hamsx_appointment_db.appointment
UNION ALL SELECT 'hamsx_notification.notification',  COUNT(*) FROM hamsx_notification.notification;

-- Expected after running:
--   specialisations           10  (kept — seeded by SpecialisationBootstrap)
--   everything else            0
