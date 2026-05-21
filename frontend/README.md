# MediCare HMS — Frontend (Angular 20)

Standalone Angular 20 SPA for the HAMS platform. Wired to the hardened
Spring Cloud Gateway at `http://localhost:8083`.

## Tech

- Angular 20 (standalone components, signals, new control flow `@if/@for`)
- Tailwind CSS 3
- RxJS 7 + HttpClient with auth + error interceptors
- Reactive Forms + form validators
- Lazy-loaded routes per role

## Quick start

```bash
cd frontend
npm install
npm start
```

App boots on http://localhost:4200.

The backend gateway must be running on http://localhost:8083 — change the
base URL in [`src/environments/environment.ts`](src/environments/environment.ts)
if you bind it elsewhere. Make sure the gateway's CORS env var allows
`http://localhost:4200`:

```
ALLOWED_ORIGINS=http://localhost:4200
```

## Login flow

The login page has three role tabs (Patient / Doctor / Admin). Use any
account you registered through the backend; the tab you pick must match
the role on the account or the UI will refuse to enter the dashboard.

- New patient/doctor: click **Create an account** on the login page.
- Admin accounts cannot self-register (backend restriction); seed one
  directly in the auth DB or via an existing admin.

Token rotation is automatic — the error interceptor catches `401`s, calls
`/auth/refresh`, and replays the original request. `logout` revokes the
token server-side.

## Folder layout

```
src/
├── app/
│   ├── app.config.ts          # bootstrap providers + interceptors
│   ├── app.routes.ts          # role-guarded lazy routes
│   ├── app.component.ts
│   ├── core/
│   │   ├── models/models.ts
│   │   ├── auth/              # service, guards, interceptors
│   │   └── api/               # one service per backend microservice
│   ├── shared/
│   │   ├── layout/            # shell, sidebar, topbar
│   │   └── ui/                # icon, stat-card
│   └── features/
│       ├── auth/              # login, register
│       ├── patient/           # 6 pages
│       ├── doctor/            # 5 pages
│       └── admin/             # 4 pages
├── environments/
└── styles.css                 # Tailwind layers + components
```

## Pages → backend routes

| Page                                  | Backend endpoint(s) used                                                |
|---------------------------------------|--------------------------------------------------------------------------|
| Login                                 | `POST /auth/login`                                                       |
| Register                              | `POST /auth/register`                                                    |
| (auto) refresh / logout               | `POST /auth/refresh`, `POST /auth/logout`                                |
| Patient → Dashboard                   | `/api/appointments/patient/{id}`, `/api/notifications/patient/unread/{id}`, `/api/patient-profiles/user/{id}`, `/api/medical-history/patient/{id}` |
| Patient → Appointments                | `/api/appointments/patient/{id}`, `/api/appointments/{id}/cancel`        |
| Patient → Book                        | `/api/specialisations`, `/api/doctor-profiles`, `/api/slots/available/doctor/{id}`, `/api/appointments/book` (saga: hold→book) |
| Patient → Medical History             | `/api/medical-history/patient/{id}`, `/api/documents/{id}` (download)    |
| Patient → Profile                     | `/api/patient-profiles/user/{id}` (GET/PUT/POST)                         |
| Patient → Notifications               | `/api/notifications/patient/{id}`, `/{id}/read`, `/patient/read-all/{id}`|
| Doctor → Dashboard                    | `/api/appointments/doctor/{id}`, `/api/slots/{doctorId}?date=`           |
| Doctor → Appointments                 | `/api/appointments/doctor/{id}`                                          |
| Doctor → Schedule                     | `/api/slots/{doctorId}?date=`, `/api/slots/bulk`, `/api/slots/{id}/block`|
| Doctor → Patients                     | derived from `/api/appointments/doctor/{id}`                             |
| Doctor → Records                      | `/api/medical-history/doctor/{id}`, `POST /api/medical-history`          |
| Admin → Dashboard / Patients / Doctors / Appointments | `/api/patient-profiles`, `/api/doctor-profiles`, `/api/specialisations`, `/api/appointments/doctor/{id}` (aggregated) |

## Security model

- Bearer token attached to every request by `auth.interceptor`.
- 401 → silent refresh attempt → original request replayed; if refresh
  also fails the user is redirected to `/login`.
- Role-aware routing via `roleGuard(['PATIENT'|'DOCTOR'|'ADMIN'])`.
- After login, the user is sent to the portal that matches their role.

## Production build

```bash
npm run build
```

Output in `dist/hams-frontend`. Set `apiBaseUrl` in
`src/environments/environment.prod.ts` to the path/host where your
gateway is reachable.

## Notes

- Designed to drop in to the existing `hams-platform` repo as a sibling
  of the Java services. No changes needed to the backend.
- Tailwind colour palette mirrors the screenshots: brand blue for
  patient, green for doctor, purple for admin. Dashboard layouts match
  the supplied designs while adding things they didn't show (search,
  status filters, pagination, cancel buttons).
- All list endpoints use the new `Page<T>` envelope from the backend.
- File downloads use `attachment` Content-Disposition (set server-side).
