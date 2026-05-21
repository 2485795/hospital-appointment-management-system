# MediCare HMS — Golden path from clean DB to a booked appointment

When in doubt, run this. Every step is verifiable in the UI **and** in MySQL.

## Step 0 — Clean slate (only when things are broken)

If you've been hitting unexplained errors, your DB has half-baked rows from
earlier debugging. Reset:

```bash
mysql -u root -p < backend/reset-demo-data.sql
```

Restart `hams-auth` from IntelliJ. You'll see:
```
Default ADMIN account REFRESHED
   email    : admin@hams.com
   password : Admin@123!
```

Restart `profile-management-service`. You'll see:
```
Seeded 10 default specialisations.
```

Verify clean:
```sql
SELECT 'Users' AS t, COUNT(*) FROM hamsx.Users
UNION ALL SELECT 'specialisations', COUNT(*) FROM hamsx_profile.specialisations
UNION ALL SELECT 'doctor_profiles', COUNT(*) FROM hamsx_profile.doctor_profiles
UNION ALL SELECT 'patient_profiles', COUNT(*) FROM hamsx_profile.patient_profiles
UNION ALL SELECT 'slots', COUNT(*) FROM hamsx_doctor_schedule.slots
UNION ALL SELECT 'appointment', COUNT(*) FROM hamsx_appointment_db.appointment;
```
Expected:
| t | count |
|---|---|
| Users | 1 (admin) |
| specialisations | 10 |
| doctor_profiles | 0 |
| patient_profiles | 0 |
| slots | 0 |
| appointment | 0 |

---

## Step 1 — Patient self-registers

1. http://localhost:4200/login → "Create an account"
2. Email `pat@hams.com` · Password `Patient1!` → **Create patient account**
3. Lands on `/patient/dashboard`
4. Click **My Profile** → fill: name `Priya Sharma`, DOB `1995-06-15`, age `28`,
   blood `O+`, phone `9876543210` → **Save changes**

Verify:
```sql
SELECT UserID, Email, Role FROM hamsx.Users;
SELECT patient_id, user_id, name FROM hamsx_profile.patient_profiles;
```
Expected: 2 users now (admin + pat); 1 patient_profile row.

---

## Step 2 — Admin issues a doctor account

1. Sign out, sign in as **admin@hams.com / Admin@123!** (Admin tab)
2. Sidebar → **All Doctors** → **Create doctor account**
3. Fill:
   - Email `dr.suresh@hams.com`
   - Click **Generate secure password** (note the value)
   - Name `Suresh Babu` · Specialisation `Cardiology` · Qualification `MD` · Experience `12` · Phone `9876500001`
4. Click **Create doctor**. Live progress:
   - ✓ Step 1 — User created (userId 3)
   - ✓ Step 2 — Profile saved (DOC-1)

Verify:
```sql
SELECT UserID, Email, Role FROM hamsx.Users WHERE Role='DOCTOR';
SELECT doctor_id, user_id, name, specialisation_id FROM hamsx_profile.doctor_profiles;
```
Expected: 1 doctor user; 1 doctor_profile row with matching user_id.

---

## Step 3 — Doctor publishes slots

1. Sign out, sign in as **dr.suresh@hams.com** (use the password from Step 2)
2. Sidebar → **My Schedule**
3. Date — pick **TOMORROW's date** (or any future date)
4. Click **Morning 9-12** preset
5. Click the big green **Add 6 slots** button

Verify:
```sql
SELECT slot_id, doctor_id, slot_date, start_time, status FROM hamsx_doctor_schedule.slots;
```
Expected: 6 rows with `status='AVAILABLE'`, real ISO dates and times.

> If `slot_date` is NULL: the date input was empty when you submitted. Run the
> reset SQL and try again with the date field filled.

---

## Step 4 — Patient books a slot

1. Sign out, sign in as **pat@hams.com**
2. Sidebar → **Book Appointment**
3. **1 · Choose a doctor** → click Dr. Suresh's tile
4. **2 · Pick a slot** → in the date strip, click the date you used in Step 3
5. Click any green time button (e.g. `09:00`)
6. Bottom card shows: Doctor — Dr. Suresh; Department — Cardiology; When — Wed, 6 May 2026 · 09:00
7. **Confirm appointment** → green "✓ Appointment #1 confirmed"
8. Auto-redirected to **My Appointments** — appointment is listed under "upcoming"

Verify:
```sql
SELECT appointment_id, patient_id, doctor_id, slot_id, status,
       appointment_date, slot_time
  FROM hamsx_appointment_db.appointment;

SELECT slot_id, status FROM hamsx_doctor_schedule.slots WHERE slot_id =
  (SELECT slot_id FROM hamsx_appointment_db.appointment LIMIT 1);
```
Expected:
- appointment row with status `SCHEDULED`
- the matching slot's status flips from `AVAILABLE` → `BOOKED`

---

## Step 5 — Doctor sees the booking and adds a record

1. Sign out, sign in as **dr.suresh@hams.com**
2. Dashboard → Today's slots show 1 BOOKED
3. Sidebar → **My Appointments** (any tab) — the new appointment is listed
4. Sidebar → **Medical Records** → **Add record**
   - Patient → pick "Priya Sharma"
   - Date of visit → today
   - Diagnosis → "Routine check-up"
   - Notes → "BP 120/80, no concerns"
5. **Save record**

Verify:
```sql
SELECT * FROM hamsx.MedicalHistory;
```
Expected: 1 row tying doctor to patient with the diagnosis text.

---

## Step 6 — Patient reviews the record

1. Sign back in as **pat@hams.com**
2. Sidebar → **Medical History** → the record from Step 5 appears

---

## Step 7 — Cancellation

1. Patient → **My Appointments** → row → **Cancel** → confirm
2. Status flips to `Cancelled`
3. SQL:
   ```sql
   SELECT slot_id, status FROM hamsx_doctor_schedule.slots WHERE slot_id =
     (SELECT slot_id FROM hamsx_appointment_db.appointment LIMIT 1);
   ```
   The slot's status flips back to `AVAILABLE` — released for re-booking.

---

## What can break this — and the bullet-proofing already in place

| Failure mode | Existing safeguard |
|---|---|
| Bad slot date typed in schedule form | Frontend now validates `yyyy-MM-dd`, refuses past dates, refuses past times if date=today (`schedule.component.ts → bulkAdd`) |
| Slot row with NULL date in DB | Patient book filters those out via `isValidSlot()` (`book.component.ts`); confirm button refuses to send a corrupt payload |
| Two patients try the same slot | Pessimistic lock + `existsBySlotIdAndStatus` pre-check in `AppointmentServiceImpl.bookAppointment` |
| Doctor created via admin but profile creation failed | "Complete profile" yellow banner on doctor pages → `/doctor/profile` self-service form |
| Admin password forgotten | `bootstrap.admin.reset-password=true` in `application.properties` — restart auth, password is back to `Admin@123!` |
| All slots for today are past | Patient book shows them dimmed + "X of Y are in the past"; date strip lets user jump to tomorrow |
| Service-to-service auth misalignment | HMAC-signed gateway envelope verified by `HeaderAuthFilter` in every downstream service |

If any step in the golden path fails, the on-screen error tells you exactly which validator triggered it. The Console logs (`F12 → Console`) carry the full backend response for any HTTP failure.
