# Comprehensive HIMS API Failure Audit Report

**Target Environment:** `http://10.68.61.135:3000/`  
**Date of Audit:** November 6, 2026  
**Methodology:** Automated full-application route navigation, DOM interaction, network request interception, and backend container status inspection.

> **Status as of the latest `main`.** All URLs below were re-checked against live services and controllers.
> - **Done:** Cause A, Cause B, Cause D, gateway routes, 14 stopped services started, commons, pmrd, admissions and `bills`. Billing migration V6 applied. Order-event charges no longer fail. Pharmacy screens use the real endpoints.
> - **Security done (not in this report):** IAM locked, OTP codes no longer returned, 11 services stopped answering without a token. A no-token sweep of 764 paths found no API data.
> - **Corrections to this report:** `rmrs-service` no longer exists. The `/api/api` nginx rewrite was deliberately not added. Items 47 and 48 are not app bugs.
> - **Done:** journals, PO requests, bank statements, eAushadhi sync, chemo regimens, nursing worklist, appointment list and departments now call real endpoints with aligned fields.
> - **Done, Blood Bank:** donor, bag, trail and indent screens connected. Cross-match now records a result, checks blood group by component, and issue needs a COMPATIBLE result (V3).
> - **Open, Blood Bank (not for clinical use yet):** compatibility tables need blood bank physician review; bags store no component, so the check uses the requisition component; donor vitals are not stored; cross-match, stock and status screens are still disabled.
> - **Done:** RCM claim list/detail/approve/reject (rcm V3, DM Approval screen wired), BCMA scan history, `kiosk/departments` (kiosk V2; table starts empty).
> - **Open, no backend found:** `tariffs`, `bank/accounts`, mortuary `/api/patient/*`, aasmaan devices and workload, PO departments and items.
> - **Open, data:** no departments on the server, `superadmin` has no unit, and nothing sets the session unit. Nursing worklist has no list, so nurses must enter an admission ID.
> - **Done:** pharmacy and payments send service tokens and use Docker URLs. Billing consumes `OrderInitiated` from Kafka.
> - **Open, other:** `appointments?status=all` returns 400. `doctorSharePercent` from orders is not saved on charges. Ordering's concession is not carried to billing. `search`, `interop` and `admin` `/internal/events` have no deliverer. No live order has been tested through to a bill.
> - **Done:** prescription dispensing, one resumable sale per prescription.
> - **Done:** first-expiry batch selection and a unique index for one sale per prescription (V4).
> - **Open, dispensing:** backend cannot check qty against the prescribed qty; never run against real stock.
> - **Off on purpose:** `kiosk-service` and `abha-service` have no authentication.
> - Delete this file once the open items are closed.

---

## 1. Executive Summary

During an end-to-end browser inspection of the HIMS web application deployed at `http://10.68.61.135:3000/`, **48 distinct failing API requests** were detected across all core clinical, operational, administrative, and patient management modules.

### Failure Breakdown by Status Code

| HTTP Status Code | Count | Primary Reason |
|---|---|---|
| **401 Unauthorized** | 41 | Route prefix duplication (`/api/api/v1/...`) routed to default fallback; or Spring Boot service configured for Basic Auth rejecting IAM Bearer tokens |
| **502 Bad Gateway** | 5 | Targeted microservice container is not running on the deployment host (`10.68.61.135`) |
| **405 Method Not Allowed** | 1 | Frontend auth submission posted to static React server (`/auth/login`) instead of API gateway (`/api/v1/auth/login`) |
| **404 Not Found** | 1 | Undefined user info verification endpoint (`/api/v1/auth/me`) |
| **Client-Side Crash** | 2 | React rendering crash (`TypeError: .map is not a function`) on `/linen` & `/chemotherapy` when receiving 401 JSON objects instead of expected arrays |

---

## 2. Root Cause Analysis

### Cause A: Double `/api/api` Route Prefix Duplication (401 Fallback)
* **Mechanism:** In frontend queries (e.g. `features/adt/queries.ts`, `features/billing/queries.ts`, `features/queue/queries.ts`, `features/lab/queries.ts`), environment variables are initialized with a fallback:
  ```typescript
  const ADT_BASE = import.meta.env.VITE_ADT_BASE ?? "/api";
  ```
  The query fetchers then append `/api/v1/...`:
  ```typescript
  fetch(`${ADT_BASE}/api/v1/beds`); // evaluates to /api/api/v1/beds
  ```
* **Gateway Impact:** The Nginx API gateway (`platform/gateway/nginx.conf`) only defines matching blocks for `/api/v1/...`. Any request with `/api/api/v1/...` bypasses microservice upstreams and hits the catch-all rule:
  ```nginx
  location / {
      proxy_pass http://reference-service:8081;
  }
  ```
  `reference-service` has no handler for `/api/api/...` and returns `401 Unauthorized`.

---

### Cause B: Authentication Model Mismatch (Bearer JWT vs. HTTP Basic Auth)
* **Mechanism:** The frontend attaches an IAM JWT Bearer token:
  `Authorization: Bearer eyJhbGci...` and sets `Cookie: access_token=...`.
* **Microservice Security Configuration:** Multiple downstream Spring Boot microservices (including `queue-service`, `appointment-service`, `reference-service`, `billing-service`) use a `DevSecurityConfig` configured with `.httpBasic()`, expecting basic authentication (`devops:devops-dev-only`).
* **Gateway Impact:** Because downstream services do not have an OAuth2/JWT resource server filter to decode and validate IAM JWTs, all non-whitelisted `/api/v1/...` endpoints return `401 Unauthorized`:
  ```json
  {"timestamp":"...","status":401,"error":"Unauthorized","path":"/api/v1/..."}
  ```

---

### Cause C: Missing / Unstarted Microservice Containers (502 Bad Gateway)
Inspection of `aditya@10.68.61.135` via SSH showed that only 12 service containers are running (`frontend`, `api-gateway`, `ops-service`, `iam`, `reference-service`, `billing-service`, `ordering-service`, `appointment-service`, `adt-service`, `queue-service`, `item-service`, `patient-service`).

The following microservices are defined in Nginx gateway routing but are not running, causing immediate `502 Bad Gateway` errors:
1. `pmrd-service` (`/api/v1/pmrd/*`)
2. `rmrs-service` (`/api/v1/journals*`)
3. `kiosk-service` (`/api/v1/kiosk/*`)
4. `rcm-service` (`/api/v1/rcm/*`)
5. `interop-service` (`/api/v1/interop/*`)

---

### Cause D: Unhandled Array Assumptions Causing White Screen UI Crashes
* On routes `/linen` and `/chemotherapy`, components invoke `.map()` directly on TanStack Query response data without verifying array type (e.g. `data.map(...)`).
* When the backend returns a 401 error response object `{ "status": 401, "error": "Unauthorized" }`, the JavaScript execution halts with:
  `Uncaught TypeError: s.map is not a function`
* This crashes the React tree and leaves the user on a blank white screen.

---

## 3. Master Inventory of Failing APIs

| # | Endpoint / Resource | Method | Status | UI Route / Origin | Error Response / Payload | Root Cause Category |
|---|---|---|---|---|---|---|
| 1 | `/api/api/v1/queue/tokens` | GET | **401** | `/`, `/queue` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 2 | `/api/api/v1/queue/counters` | GET | **401** | `/`, `/queue` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 3 | `/api/api/v1/beds/available` | GET | **401** | `/` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 4 | `/api/api/v1/lab/orders` | GET | **401** | `/`, `/lab` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 5 | `/api/masters` | GET | **401** | `/masters` | `{"status":401,"error":"Unauthorized"}` | Cause B (Missing Bearer auth support) |
| 6 | `/api/api/v1/dashboard/counts` | GET | **401** | `/reports/dashboard` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 7 | `/api/api/v1/bills?page=0&size=100` | GET | **401** | `/billing/dashboard` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 8 | `/api/api/v1/bills?page=0&size=20` | GET | **401** | `/billing` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 9 | `/api/v1/departments` | GET | **401** | `/m/op/addAppointment` | `{"status":401,"error":"Unauthorized"}` | Cause B (Reference-service Basic auth only) |
| 10 | `/api/v1/appointments?status=all` | GET | **401** | `/m/op/appointmentList` | `{"status":401,"error":"Unauthorized"}` | Cause B (Appointment-service Basic auth only) |
| 11 | `/api/api/v1/rad-orders` | GET | **401** | `/radiology` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 12 | `/api/api/v1/pharmacy/interventions` | GET | **401** | `/pharmacy` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 13 | `/api/api/v1/pharmacy/sale-returns` | GET | **401** | `/pharmacy` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 14 | `/api/api/v1/pharmacy/item-sales` | GET | **401** | `/pharmacy` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 15 | `/api/v1/blood-bags` | GET | **401** | `/bloodbank` | `{"status":401,"error":"Unauthorized"}` | Cause B (Bearer rejected or service down) |
| 16 | `/api/v1/blood-bags/stock` | GET | **401** | `/bloodbank` | `{"status":401,"error":"Unauthorized"}` | Cause B (Bearer rejected or service down) |
| 17 | `/api/api/v1/ot/schedules` | GET | **401** | `/ot` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 18 | `/api/api/v1/beds` | GET | **401** | `/adt` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 19 | `/api/api/v1/admissions?active=true` | GET | **401** | `/adt` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 20 | `/api/api/v1/adt/census` | GET | **401** | `/adt` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 21 | `/api/api/v1/transport/vehicles` | GET | **401** | `/transport` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 22 | `/api/api/v1/grievance-severities` | GET | **401** | `/grievance` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 23 | `/api/api/v1/grievances/counts` | GET | **401** | `/grievance` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 24 | `/api/api/v1/grievances` | GET | **401** | `/grievance` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 25 | `/api/api/v1/grievance-categories` | GET | **401** | `/grievance` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 26 | `/api/api/v1/nursing/worklist` | GET | **401** | `/worklists` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 27 | `/api/v1/pmrd/jsy-forms?formType=J1` | GET | **502** | `/pmrd` | `502 Bad Gateway` (nginx HTML) | Cause C (`pmrd-service` container not running) |
| 28 | `/api/v1/journals` | GET | **502** | `/rmrs` | `502 Bad Gateway` (nginx HTML) | Cause C (`rmrs-service` container not running) |
| 29 | `/api/api/rest/.../getBioMedWasteCount` | POST | **401** | `/bmw` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 30 | `/api/api/rest/.../getbioMedicalWasteStatus` | POST | **401** | `/bmw` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 31 | `/api/api/v1/file-categories` | GET | **401** | `/files` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 32 | `/api/v1/chambers` | GET | **401** | `/mortuary` | `{"status":401,"error":"Unauthorized"}` | Cause B (Mortuary auth / service unmapped) |
| 33 | `/api/v1/tariffs` | GET | **401** | `/tariffs` | `{"status":401,"error":"Unauthorized"}` | Cause B (Tariff service Bearer auth rejected) |
| 34 | `/api/v1/kiosk/departments` | GET | **502** | `/kiosk/appointment` | `502 Bad Gateway` (nginx HTML) | Cause C (`kiosk-service` container not running) |
| 35 | `/api/api/v1/ejs/asha-work` | GET | **401** | `/ejs` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 36 | `/api/api/v1/ejs/asha-workers` | GET | **401** | `/ejs` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 37 | `/api/api/v1/bcma/bcma-scans` | GET | **401** | `/bcma` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 38 | `/api/v1/rcm/claims` | GET | **502** | `/rcm` | `502 Bad Gateway` (nginx HTML) | Cause C (`rcm-service` container not running) |
| 39 | `/api/cases?page=0&size=20` | GET | **401** | `/aasmaan` | `{"status":401,"error":"Unauthorized"}` | Cause B (Route missing `/v1` prefix or unauthenticated) |
| 40 | `/api/v1/interop/sync-statuses` | GET | **502** | `/interop` | `502 Bad Gateway` (nginx HTML) | Cause C (`interop-service` container not running) |
| 41 | `/api/commons/config` | GET | **401** | `/commons/config` | `{"status":401,"error":"Unauthorized"}` | Cause B (Fallback to reference-service) |
| 42 | `/api/commons/audit/by-entity` | GET | **401** | `/commons/audit` | `{"status":401,"error":"Unauthorized"}` | Cause B (Fallback to reference-service) |
| 43 | `/api/forms/specialties` | GET | **401** | `/forms` | `{"status":401,"error":"Unauthorized"}` | Cause B (Fallback to reference-service) |
| 44 | `/api/forms` | GET | **401** | `/forms` | `{"status":401,"error":"Unauthorized"}` | Cause B (Fallback to reference-service) |
| 45 | `/api/forms/submissions/patient/1` | GET | **401** | `/forms/submissions` | `{"status":401,"error":"Unauthorized"}` | Cause B (Fallback to reference-service) |
| 46 | `/api/api/v1/patients/search?q=...` | GET | **401** | `/patients` | `{"status":401,"error":"Unauthorized"}` | Cause A (Double `/api/api` prefix) |
| 47 | `/auth/login` | POST | **405** | `/auth/login` (Auth form) | `405 Method Not Allowed` | Cause D (Sent to React static server instead of `/api/v1/auth/login`) |
| 48 | `/api/v1/auth/me` | GET | **404** | Auth validation check | `{"status":404,"error":"Not Found"}` | Cause D (Endpoint non-existent in IAM service) |

---

## 4. UI Page Crash Details (React Whitescreen)

### Route 1: `/linen`
* **Trigger:** Navigating to `/linen`
* **Error:** `Uncaught TypeError: s.map is not a function`
* **Root Cause:** The query returns `{ "status": 401, "error": "Unauthorized" }` from `/api/api/v1/linen/inventory`. The component assumes the result is always an Array and executes `data.map(...)` without checking `Array.isArray(data)`.

### Route 2: `/chemotherapy`
* **Trigger:** Navigating to `/chemotherapy`
* **Error:** `Uncaught TypeError: s.map is not a function`
* **Root Cause:** The query returns a 401 Unauthorized object. The component calls `.map()` on the non-array response, triggering an unhandled React runtime error.

---

## 5. Remediation Plan

### Step 1: Frontend Route Base Fix (Immediate Resolution for Cause A)
In frontend code, standardize all API URL base configurations.
* Replace:
  ```typescript
  const API_BASE = import.meta.env.VITE_SERVICE_BASE ?? "/api";
  fetch(`${API_BASE}/api/v1/resource`);
  ```
* With:
  ```typescript
  const API_BASE = import.meta.env.VITE_SERVICE_BASE ?? "";
  fetch(`${API_BASE}/api/v1/resource`);
  ```
  *(Or if `API_BASE` is `"/api"`, change fetch paths to `${API_BASE}/v1/resource`).*

### Step 2: Gateway Workaround (Temporary Immediate Hotfix)
In `platform/gateway/nginx.conf`, add a rewrite rule for double `/api` paths:
```nginx
rewrite ^/api/api/(.*)$ /api/$1 last;
```
This ensures that any client misconfigurations requesting `/api/api/v1/...` are seamlessly rewritten to `/api/v1/...` before hitting upstream proxy blocks.

### Step 3: Align Service Security Authentication (Resolution for Cause B)
Configure downstream microservices to validate IAM Bearer JWTs:
* In Spring Boot services, add `spring-boot-starter-oauth2-resource-server` or install a shared JWT validation filter that extracts and validates the Bearer token issued by IAM service (`aditya@10.68.61.135:8080/api/v1/auth`).

### Step 4: Launch Missing Microservices (Resolution for Cause C)
Run docker-compose on `10.68.61.135` to spin up missing containers:
```bash
ssh aditya@10.68.61.135 "cd /home/aditya/office-work/hims && docker compose up -d pmrd-service rmrs-service kiosk-service rcm-service interop-service"
```

### Step 5: Defensive UI Rendering (Resolution for Cause D)
Ensure array fallbacks in React hooks:
```typescript
const items = Array.isArray(data) ? data : [];
```
This prevents white screen crashes when network requests fail or return error JSON payloads.
