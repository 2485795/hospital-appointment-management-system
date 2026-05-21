# MediCare HMS — End-to-End test script

The exact sequence to verify every critical path works in a fresh database.

## Prerequisites

1. **MySQL** is running with the 5 `hamsx*` databases created (see `backend/SETUP.md`).
2. **Backend** is up — easiest way:
   ```powershell
   cd backend
   .\stop-all.ps1   # in case anything is leftover
   .\run-all.ps1
   ```
   Wait ~90 s for all services to register with Eureka. Verify:
   - http://localhost:8761 → all 7 services UP
   - http://localhost:8083/actuator/health → `{"status":"UP"}`
3. **Frontend** is up — `cd frontend && npm start` → http://localhost:4200

The auth-service log will print:
```
=========================================================
 Default ADMIN account created
   email    : admin@hams.com
   password : Admin@123!
=========================================================
```
The profile-service log will print:
```
Seeded 10 default specialisations.
```

---

## Test 1 — Patient signup → profile → dashboard

1. http://localhost:4200/login → "Create an account"
2. Email `pat1@hams.com`, password `Patient1!`, click **Create patient account**
3. Lands on `/patient/dashboard` — title "Good {morning/afternoon/evening}, pat1"
4. Click **My Profile** in sidebar
5. Fill: Name `Priya Sharma`, DOB `1995-06-15`, Age `28`, Blood `O+`, Phone `9876543210`, Email pre-filled
6. **Save changes** → green "✓ Profile saved." appears
7. Back to **Overview** → profile card shows the data, "Active · PAT-1"

**Expected SQL state:**
```
hamsx.Users          → 1 row, role=PATIENT
hamsx_profile.patient_profiles → 1 row matching userId
```

---

## Test 2 — Admin creates a doctor

1. Sign out, sign in as **admin@hams.com / Admin@123!** (Admin tab)
2. Lands on `/admin/dashboard`
3. Sidebar → **All Doctors**
4. Click **+ Create doctor account**
5. Fill:
   - Email `dr.suresh@hams.com`
   - Click **Generate secure password** (copy the value displayed)
   - Name `Suresh Babu`
   - Specialisation `Cardiology` (dropdown is pre-seeded with 10)
   - Qualification `MD`
   - Experience `12`
   - Phone `9876500001`
6. Click **Create doctor**
7. Live progress panel shows:
   - ✓ Step 1 — User created (userId 3)
   - ✓ Step 2 — Profile saved (DOC-1)
8. Row appears in the table

**If step 2 fails with 403/400/etc**, the on-screen progress panel shows the exact field/reason. The user account stays in `hamsx.Users` — clean up with `DELETE FROM hamsx.Users WHERE Email='dr.suresh@hams.com'` before retrying, OR have the doctor sign in and complete the profile themselves (see Test 3).

---

## Test 3 — Doctor self-service profile completion

(Use this if the admin's chained call fails, or as the normal onboarding flow.)

1. Sign in as **dr.suresh@hams.com / `<the password from Test 2>`** (Doctor tab)
2. Yellow banner appears on the dashboard: "Welcome, Dr. Babu — finish your profile"
3. Click **Complete profile**
4. Form is pre-filled with email; complete:
   - Name `Suresh Babu`
   - Phone `9876500001`
   - Specialisation `Cardiology`
   - Qualification `MD`
   - Experience `12`
5. **Save profile** → bounces to `/doctor/schedule`

---

## Test 4 — Doctor publishes slots

1. Still signed in as Suresh
2. **My Schedule** (sidebar)
3. **Date** → pick **tomorrow's date** (so morning slots aren't past)
4. Click **Morning 9-12** preset → times field fills
5. Big green button reads **Add 6 slots** → click
6. Below, the day grid shows 6 emerald-green AVAILABLE slot tiles for tomorrow
7. Repeat with **Afternoon 2-5** for the day after (optional)

**Expected SQL state:**
```
hamsx_doctor_schedule.slots → 6 rows with status='AVAILABLE', doctor_id=DOC-1
```

---

## Test 5 — Patient books an appointment

1. Sign out, sign back in as `pat1@hams.com` (Patient tab)
2. Sidebar → **Book Appointment**
3. **1 · Choose a doctor** → click the Dr. Suresh Babu tile (highlights blue)
4. **2 · Pick a slot** date strip shows today + 6 days
5. Click **tomorrow's date** in the strip → 6 slot buttons appear (09:00 etc.)
6. Click `09:00` → it turns blue (selected); the bottom card updates
7. Click **Confirm appointment** → green "✓ Appointment #1 confirmed."
8. Auto-redirected to **My Appointments** after 1 s — the appointment is listed with "Scheduled" status and a Cancel button

**Expected SQL state:**
```
hamsx_appointment_db.appointment → 1 row, status=SCHEDULED, slotId=N
hamsx_doctor_schedule.slots      → that slot's status=BOOKED
```

---

## Test 6 — Doctor sees and completes the appointment

1. Sign out, sign in as `dr.suresh@hams.com`
2. Dashboard → "Today's appointments" (empty — booking is for tomorrow)
3. Sidebar → **My Appointments** — the booking shows under the **all** filter
4. Sidebar → **Medical Records** → **Add record**:
   - Patient → pick "Priya Sharma" from the dropdown (driven by appointment list)
   - Date of visit → today
   - Diagnosis `Routine check-up`
   - Notes `BP 120/80, no concerns`
5. **Save record** → green "Record saved" appears

---

## Test 7 — Patient reviews the record

1. Sign out, sign back in as `pat1@hams.com`
2. Sidebar → **Medical History** → the record from Test 6 is visible

---

## Test 8 — Cancellation flow

1. As patient → **My Appointments** → upcoming tab → **Cancel** on the booking
2. Confirm dialog → row's status flips to `Cancelled`
3. The slot is released — sign in as Suresh, refresh the schedule, that slot is `AVAILABLE` again

---

## Common red herrings — and what's actually true

| Symptom | Likely cause | Fix |
|---|---|---|
| **"No doctors yet" in admin** | profile-management-service hasn't been restarted after backend code changes | `.\stop-all.ps1` then `.\run-all.ps1` |
| **"No upcoming slots" for picked doctor** | All published slots are for today's already-past times | Doctor publishes slots for tomorrow; patient picks tomorrow on the date strip |
| **`401` on every page** | JWT expired (15 min default) | Sign out / sign in again — the auto-refresh will also kick in |
| **`403 doctor profile` on doctor schedule** | Doctor user exists but profile doesn't | Doctor clicks **Complete profile** banner → fills form → done |
| **Admin "Create doctor" stops at step 1** | `bootstrap.admin.password` mismatch — old admin row in DB with old password | `DELETE FROM hamsx.Users WHERE Email='admin@hams.com'`, restart auth, sign in fresh |

---

## Healthy state checks

```sql
USE hamsx;          SELECT UserID, Email, Role FROM Users;
USE hamsx_profile;  SELECT * FROM specialisations;
                    SELECT * FROM doctor_profiles;
                    SELECT * FROM patient_profiles;
USE hamsx_doctor_schedule;  SELECT * FROM slots;
USE hamsx_appointment_db;   SELECT * FROM appointment;
USE hamsx_notification;     SELECT * FROM notification ORDER BY notificationid DESC LIMIT 5;
```
