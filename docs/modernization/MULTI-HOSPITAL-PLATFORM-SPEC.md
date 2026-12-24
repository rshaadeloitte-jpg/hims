# Multi-Hospital Platform — Spec

Turns the single-hospital HIMS into a platform that many hospitals can register on.

## 1. Model

- **Hospital = unit.** A hospital's id is the `unit_id` every service already carries, and it is
  the `unit` claim in the IAM JWT. Master data is already unit-scoped through the `unitId`
  query parameter of `/api/v1/masters/{entity}`.
- **IAM owns the hospital registry** (`ihms_iam.t_hospital`). No other service's schema changes.
- **Roles**
  - `superadmin` (new) — platform operator. `unit_id` is NULL. Sees every hospital, can
    create / suspend hospitals and can enter any hospital.
  - `admin` — admin of ONE hospital: the one in the user's `unit_id`. This is the existing
    role; what is new is that it is confined to its own hospital.
  - `staff`, `patient` — unchanged.
- Existing data belongs to hospital id **1** ("Default Hospital"). New hospitals get ids from 1001.

## 2. Database — `services/iam/src/main/resources/db/migration/V6__multi_hospital.sql`

```sql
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
    lifecycle_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',     -- ACTIVE | SUSPENDED
    onboarding_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',   -- PENDING | IN_PROGRESS | COMPLETED
    onboarding_step INTEGER NOT NULL DEFAULT 0,
    status BOOLEAN NOT NULL DEFAULT TRUE,
    added_by BIGINT,
    added_datetime TIMESTAMP(3),
    updated_by BIGINT,
    updated_datetime TIMESTAMP(3),
    CONSTRAINT pk_hospital PRIMARY KEY (id),
    CONSTRAINT uq_hospital_code UNIQUE (code)
);
```

Plus, in the same migration (all idempotent):

- seed hospital id 1: code `DEFAULT`, name `Default Hospital`, `onboarding_status='COMPLETED'`,
  `ON CONFLICT DO NOTHING`;
- `SELECT setval(pg_get_serial_sequence('ihms_iam.t_hospital','id'), GREATEST((SELECT MAX(id) FROM ihms_iam.t_hospital), 1000));`
- seed role `superadmin` ("Platform super administrator") in `t_userrolemaster`, `ON CONFLICT (code) DO NOTHING`;
- grant role `superadmin` to the user `superadmin` (same NOT EXISTS pattern as V3);
- `UPDATE t_userdetails SET unit_id = 1 WHERE unit_id IS NULL AND username <> 'superadmin'`
  and the same backfill for `t_userroles` rows of those users.

## 3. JWT

`JwtTokenService.issue` keeps its claims (`sub`, `uid`, `roles`, `unit`) and adds:

| claim | meaning |
|---|---|
| `name` | user's full name (omit when null) |
| `hname` | hospital name for `unit` (omit when no unit) |
| `hcode` | hospital code for `unit` (omit when no unit) |
| `act` | present (= the super admin's username) only on a token minted by "enter hospital" |

Keep the existing `issue(String, Long, List<String>, Long)` overload working.

The `JwtAuthenticationFilter` must expose the caller's user id and unit id to controllers
(e.g. `auth.setDetails(new AuthContext(userId, unitId))`); the principal stays the username string.

## 4. API (all under IAM, JSON, errors use the existing `ApiError` shape)

`HospitalView`:
```json
{ "id": 1001, "code": "CITYCARE", "name": "City Care Hospital", "hospitalType": "MULTI_SPECIALITY",
  "bedCapacity": 120, "registrationNo": "…", "addressLine1": "…", "city": "…", "state": "…",
  "country": "…", "pincode": "…", "contactNo": "…", "email": "…",
  "lifecycleStatus": "ACTIVE", "onboardingStatus": "PENDING", "onboardingStep": 0,
  "createdAt": "2026-11-12T10:00:00Z" }
```

`RegisterHospitalRequest`:
```json
{ "hospitalName": "…(required, ≤255)", "hospitalCode": "…(optional; 3-32 chars A-Z 0-9 _ -; generated from the name when blank)",
  "hospitalType": "…", "bedCapacity": 120, "registrationNo": "…", "addressLine1": "…",
  "city": "…", "state": "…", "country": "…", "pincode": "…",
  "contactNo": "…(required)", "email": "…(required, email)",
  "adminFullName": "…(required)", "adminUsername": "…(required, 3-100)", "adminPassword": "…(required, 8-72)",
  "adminEmail": "…(optional; defaults to email)" }
```
Text fields are capped at their column size and `bedCapacity` at 1-99999. `country` must be a name listed in iam's
`country-rules.json`. `registrationNo`, `contactNo` and `pincode` must match that country's pattern; the file's `""` entry
covers whatever a country does not define. `PUT /hospitals/current` applies the same checks. Failures are 400 `IAM003`.
The frontend keeps an identical copy (`features/platform/countryRules.json`), and an iam test fails if the two differ.

### 4.1 Public

| Method | Path | Result |
|---|---|---|
| POST | `/api/v1/hospitals/register` | 201 `{ "hospital": HospitalView, "adminUserId": 5, "adminUsername": "…", "accessToken": "…", "tokenType": "Bearer", "expiresInSeconds": 1800 }`. Creates the hospital (ACTIVE, onboarding PENDING) and its first user with the `admin` role and `unit_id` = the new hospital id, in ONE transaction, then issues a token so the onboarding wizard can start at once. |

Errors: `IAM010` hospital code already exists, `IAM005` username already exists (both 400 through `InvalidRequestException`).
Codes are stored upper-case. Must be `permitAll` in BOTH `SecurityConfig` and `DevSecurityConfig`.

### 4.2 Hospital scope (any authenticated user whose token has a `unit`)

| Method | Path | Rule |
|---|---|---|
| GET | `/api/v1/hospitals/current` | HospitalView of the token's unit. 404 `IAM011` when the token has no unit or the hospital does not exist. |
| PUT | `/api/v1/hospitals/current` | role `admin` or `superadmin`. Updates profile fields (name, hospitalType, bedCapacity, registrationNo, address…, contactNo, email). `code` is immutable. |
| PUT | `/api/v1/hospitals/current/onboarding` | role `admin` or `superadmin`. Body `{ "step": 2, "completed": false }`. Sets `onboarding_step`; status becomes `IN_PROGRESS`, or `COMPLETED` when `completed` is true. Returns HospitalView. |

### 4.3 Platform (role `superadmin` only — `/api/v1/platform/**`)

| Method | Path | Result |
|---|---|---|
| GET | `/api/v1/platform/summary` | `{ "totalHospitals", "activeHospitals", "suspendedHospitals", "onboardingCompleted", "onboardingPending", "totalUsers", "registeredLast30Days" }` (`onboardingPending` counts PENDING + IN_PROGRESS) |
| GET | `/api/v1/platform/hospitals?search=&lifecycleStatus=` | array of HospitalView plus `"userCount"` and `"adminUsername"` (first active admin of that hospital, may be null), newest first. `search` matches code or name, case-insensitive. |
| GET | `/api/v1/platform/hospitals/{id}` | same shape, one hospital; 404 `IAM011` |
| POST | `/api/v1/platform/hospitals` | body = RegisterHospitalRequest; 201 with the same shape as a list row (no token) |
| PUT | `/api/v1/platform/hospitals/{id}/status` | body `{ "lifecycleStatus": "ACTIVE" \| "SUSPENDED" }`; hospital 1 can be suspended like any other |
| POST | `/api/v1/platform/hospitals/{id}/access` | "Enter hospital": returns a `LoginResponse` whose token has `unit` = that hospital, the super admin's own roles, and `act` = super admin username. 400 `IAM012` when the hospital is suspended. |

### 4.4 Changes to existing endpoints

- `LoginResponse` gains `fullName`, `unitId`, `hospitalName`, `hospitalCode`, `onboardingCompleted`
  (nullable; null for a super admin outside a hospital). Existing fields keep their names and order.
- Login is refused with 401 `IAM009` "Hospital is suspended" when the user's hospital is
  SUSPENDED (super admins are never blocked).
- `/api/v1/users/**` — tenant confinement for callers that are NOT `superadmin`:
  - list: always filtered to the caller's unit (a `unitId` parameter naming another unit is ignored);
  - create: `unitId` is forced to the caller's unit;
  - get / update / assign roles on a user of another unit → 404 `IAM006`;
  - update may not move a user to another unit;
  - granting the `superadmin` role → 400 `IAM013`.
  A caller with no unit and no `superadmin` role gets 403.
- `/api/v1/roles/**`, `/api/v1/permissions/**`: unchanged.

## 5. Frontend

### 5.1 Session helpers (`features/auth/session.ts`)
`getSessionClaims()` returning `{ username, name, roles: string[], unitId?: number, hospitalName?, hospitalCode?, actingAs?: string }`,
`isSuperAdmin()`, `isHospitalAdmin()`, `currentUnitId()`.

"Enter hospital" keeps the platform token: before replacing the session token, save the
current one under `localStorage['platform_token']`; "Exit hospital" restores it and removes the
key. `clearSession()` must also remove `platform_token`.

### 5.2 Routes

| Path | Who | Page |
|---|---|---|
| `/register-hospital` | public | Hospital self-registration (hospital details + first admin account). On success: persist the returned token, go to `/onboarding`. Linked from the login page ("Register your hospital"). |
| `/onboarding` | hospital admin | Quick onboarding wizard (below). |
| `/platform` | super admin | Platform dashboard: summary tiles (total / active / suspended hospitals, onboarding pending, total users, new in 30 days), searchable hospital table (code, name, city, status badge, onboarding badge, users, admin, registered on) with row actions **Open** (enter hospital → `/`), **Suspend / Activate**, and an **Add hospital** dialog. |

Routing rules:
- after login: super admin with no unit → `/platform`; hospital admin whose `onboardingCompleted` is false → `/onboarding`; otherwise the existing destination.
- `/platform` is guarded: non-super-admins are redirected to `/`.
- while a super admin is inside a hospital (`actingAs` set) the top header shows a banner
  "Viewing <hospital name> as super admin" with an **Exit hospital** button that restores the
  platform token and returns to `/platform`.
- the top header shows the current hospital name for everyone who has one.

### 5.3 Sidebar
- New section **Platform** (first) with "Hospitals" → `/platform`, visible to super admins only.
- "Hospital Setup" item under Masters & Admin points to `/onboarding`, labelled "Hospital Onboarding",
  visible to `admin` / `superadmin` only. "User Admin" visible to `admin` / `superadmin` only.
- `NAV_SECTIONS` stays the full static list (tests and header search use it); add an optional
  `roles?: string[]` on sections and items and filter at render time.

### 5.4 Onboarding wizard (`features/platform/OnboardingWizard.tsx`)
A stepper; each step saves on "Save & continue" and calls
`PUT /api/v1/hospitals/current/onboarding` with the step index. Steps can be skipped.

1. **Hospital profile** — edit HospitalView fields (`PUT /api/v1/hospitals/current`), then make sure the
   unit master exists: `GET /api/v1/masters/unitmaster/{hospitalId}`; on 404
   `POST /api/v1/masters/unitmaster` with `{ id: hospitalId, code, name, addressline1, city, state, country, pincode, contactno, email }`,
   otherwise `PUT` the same fields.
2. **Departments** — add rows (code, description, clinical yes/no) with a "Use standard set" button that
   pre-fills General Medicine, General Surgery, Paediatrics, Obstetrics & Gynaecology, Orthopaedics,
   Emergency, Radiology, Laboratory, Pharmacy. Saved with `POST /api/v1/masters/departmentmaster?unitId=<hospitalId>`.
   Already-saved departments (`GET /api/v1/masters/departmentmaster?unitId=`) are listed and not re-posted.
3. **Doctors** — add rows (first name, last name) → `POST /api/v1/masters/doctor?unitId=`. Optional.
4. **Staff users** — add rows (full name, username, password, role admin/staff) → `POST /api/v1/users`
   with `unitId` and `roleIds` (role ids looked up from `GET /api/v1/roles`). Optional.
5. **Finish** — summary of what was configured; "Complete onboarding" sends `completed: true` and goes to `/`.

Use `mastersApi` from `src/api/client.ts` for master calls.

### 5.5 Layout bug — sidebar does not follow the page
`global.css` has `html, body, #root { overflow-x: hidden; }`. That turns `body` and `#root` into scroll
containers, so `position: sticky` on the sidebar and the top header stops working: on a long page
they scroll away with the content. Fix: use `overflow-x: clip` (keep a `hidden` fallback only on
`html`), and verify the sidebar stays pinned under the header with its own internal scroll while
the page scrolls.

## 6. Gateway
`platform/gateway/nginx.conf`: route `/api/v1/hospitals` and `/api/v1/platform` to `iam:8080`
(same block style as `/api/v1/users`).

## 7. Out of scope (not done in this change)
Row-level hospital filtering inside the other eleven services' transactional data (patients, bills,
appointments…). Those tables carry `unit_id`, but their endpoints do not yet derive it from the token.
