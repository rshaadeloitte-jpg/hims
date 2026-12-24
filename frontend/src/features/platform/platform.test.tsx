import { describe, it, expect, beforeEach, vi } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Routes, Route } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { Provider } from "../../components/ui/provider";
import { clearSession, persistToken, getSessionClaims, isSuperAdmin, isHospitalAdmin, currentUnitId, enterHospital, exitHospital } from "../auth/session";
import { RequireSuperAdmin } from "./RequireSuperAdmin";
import { Sidebar } from "../../components/layout/Sidebar";
import { RegisterHospitalPage } from "./RegisterHospitalPage";
import { PlatformDashboardPage } from "./PlatformDashboardPage";
import { OnboardingWizard } from "./OnboardingWizard";
import { COUNTRIES, COUNTRY_FIELDS, fieldRules } from "./countryRules";
import { registerHospitalSchema } from "./zodSchema";

function makeJwt(payload: Record<string, unknown>): string {
  const h = btoa(JSON.stringify({ alg: "HS256", typ: "JWT" }));
  const b = btoa(JSON.stringify(payload));
  return `${h}.${b}.sig`;
}
function qc() { return new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } }); }

beforeEach(() => {
  localStorage.clear(); sessionStorage.clear();
  document.cookie = "access_token=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/";
  vi.restoreAllMocks();
});

describe("session helpers platform", () => {
  it("getSessionClaims parses roles and hospital fields", () => {
    const token = makeJwt({ sub: "superadmin", roles: ["superadmin"], exp: Math.floor(Date.now()/1000)+3600, hname: "City Care", hcode: "CITY", unit: 1001 });
    persistToken(token);
    const c = getSessionClaims();
    expect(c?.username).toBe("superadmin");
    expect(c?.roles).toContain("superadmin");
    expect(c?.hospitalName).toBe("City Care");
    expect(c?.unitId).toBe(1001);
  });
  it("isSuperAdmin and isHospitalAdmin", () => {
    persistToken(makeJwt({ sub: "su", roles: ["superadmin"], exp: Math.floor(Date.now()/1000)+3600 }));
    expect(isSuperAdmin()).toBe(true);
    expect(isHospitalAdmin()).toBe(false);
    clearSession();
    persistToken(makeJwt({ sub: "adm", roles: ["admin"], unit: 1, exp: Math.floor(Date.now()/1000)+3600 }));
    expect(isSuperAdmin()).toBe(false);
    expect(isHospitalAdmin()).toBe(true);
    expect(currentUnitId()).toBe(1);
  });
  it("enterHospital saves platform_token and exitHospital restores", () => {
    const pToken = makeJwt({ sub: "superadmin", roles: ["superadmin"], exp: Math.floor(Date.now()/1000)+3600 });
    persistToken(pToken);
    const hToken = makeJwt({ sub: "superadmin", roles: ["superadmin"], unit: 1001, act: "superadmin", exp: Math.floor(Date.now()/1000)+3600 });
    enterHospital(hToken);
    expect(localStorage.getItem("platform_token")).toBe(pToken);
    expect(getSessionClaims()?.actingAs).toBe("superadmin");
    exitHospital();
    expect(localStorage.getItem("platform_token")).toBeNull();
    expect(getSessionClaims()?.actingAs).toBeUndefined();
  });
  it("clearSession removes platform_token", () => {
    localStorage.setItem("platform_token", "x");
    persistToken(makeJwt({ sub: "a", exp: Math.floor(Date.now()/1000)+3600 }));
    clearSession();
    expect(localStorage.getItem("platform_token")).toBeNull();
  });
});

describe("RequireSuperAdmin", () => {
  it("redirects non super admin to /", () => {
    persistToken(makeJwt({ sub: "user", roles: ["staff"], exp: Math.floor(Date.now()/1000)+3600 }));
    render(
      <Provider><MemoryRouter initialEntries={["/platform"]}><Routes><Route path="/platform" element={<RequireSuperAdmin><div>Platform</div></RequireSuperAdmin>} /><Route path="/" element={<div>Home</div>} /></Routes></MemoryRouter></Provider>
    );
    expect(screen.getByText("Home")).toBeInTheDocument();
  });
  it("allows super admin", () => {
    persistToken(makeJwt({ sub: "superadmin", roles: ["superadmin"], exp: Math.floor(Date.now()/1000)+3600 }));
    render(
      <Provider><MemoryRouter initialEntries={["/platform"]}><Routes><Route path="/platform" element={<RequireSuperAdmin><div>Platform Content</div></RequireSuperAdmin>} /></Routes></MemoryRouter></Provider>
    );
    expect(screen.getByText("Platform Content")).toBeInTheDocument();
  });
});

describe("Sidebar platform visibility", () => {
  it("hides Platform for normal user", () => {
    persistToken(makeJwt({ sub: "user", roles: ["staff"], exp: Math.floor(Date.now()/1000)+3600 }));
    render(<Provider><MemoryRouter initialEntries={["/"]}><Sidebar collapsed={false} mobileOpen={true} onCloseMobile={() => {}} /></MemoryRouter></Provider>);
    expect(screen.queryByText("Platform")).not.toBeInTheDocument();
  });
  it("shows Platform for super admin", () => {
    persistToken(makeJwt({ sub: "superadmin", roles: ["superadmin"], exp: Math.floor(Date.now()/1000)+3600 }));
    render(<Provider><MemoryRouter initialEntries={["/"]}><Sidebar collapsed={false} mobileOpen={true} onCloseMobile={() => {}} /></MemoryRouter></Provider>);
    expect(screen.getByText("Platform")).toBeInTheDocument();
  });
});

describe("RegisterHospitalPage", () => {
  it("validation required fields and password min 8", async () => {
    const { registerHospitalSchema } = await import("./zodSchema");
    const empty = registerHospitalSchema.safeParse({ hospitalName: "", contactNo: "", email: "", adminFullName: "", adminUsername: "", adminPassword: "" });
    expect(empty.success).toBe(false);
    if (!empty.success) {
      const paths = empty.error.issues.map((e) => e.path.join("."));
      expect(paths).toEqual(expect.arrayContaining(["hospitalName", "contactNo", "email", "adminFullName", "adminUsername", "adminPassword"]));
    }
    const shortPw = registerHospitalSchema.safeParse({ hospitalName: "H", contactNo: "1", email: "a@b.com", adminFullName: "A", adminUsername: "adm", adminPassword: "short" });
    expect(shortPw.success).toBe(false);
    if (!shortPw.success) expect(shortPw.error.issues.some((e) => e.path.includes("adminPassword"))).toBe(true);
    // also render page to ensure it mounts without crash
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><RegisterHospitalPage /></QueryClientProvider></MemoryRouter></Provider>);
    expect(screen.getByText(/Register your hospital/)).toBeInTheDocument();
  });
  it("successful submit persists token", async () => {
    const user = userEvent.setup();
    const tok = makeJwt({ sub: "admin", roles: ["admin"], unit: 1001, exp: Math.floor(Date.now()/1000)+3600 });
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockImplementation(async () => ({ ok: true, status: 201, json: async () => ({ hospital: { id: 1001, code: "CITY", name: "City Care" }, adminUserId: 5, adminUsername: "cityadmin", accessToken: tok, tokenType: "Bearer", expiresInSeconds: 1800 }), text: async () => "" } as unknown as Response));
    const { container } = render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><RegisterHospitalPage /></QueryClientProvider></MemoryRouter></Provider>);
    const get = (id: string) => {
      const el = container.querySelector(`#${id}`) as HTMLInputElement | null;
      if (!el) throw new Error(`missing #${id}`);
      return el;
    };
    await user.type(get("hospitalName"), "City Care");
    await user.type(get("contactNo"), "9876543210");
    await user.type(get("email"), "city@example.com");
    await user.type(get("adminFullName"), "Admin User");
    await user.type(get("adminUsername"), "cityadmin");
    await user.type(get("adminPassword"), "password123");
    await user.click(screen.getByRole("button", { name: /register hospital/i }));
    await waitFor(() => expect(fetchSpy).toHaveBeenCalled(), { timeout: 2000 });
    await waitFor(() => expect(localStorage.getItem("access_token")).toBe(tok), { timeout: 2000 });
  });
});

describe("PlatformDashboardPage", () => {
  it("renders summary tiles and hospital rows from mocked fetch", async () => {
    persistToken(makeJwt({ sub: "superadmin", roles: ["superadmin"], exp: Math.floor(Date.now()/1000)+3600 }));
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url: RequestInfo | URL) => {
      const u = String(url);
      if (u.includes("/platform/summary")) return { ok: true, status: 200, json: async () => ({ totalHospitals: 3, activeHospitals: 2, suspendedHospitals: 1, onboardingCompleted: 1, onboardingPending: 2, totalUsers: 42, registeredLast30Days: 1 }) } as Response;
      if (u.includes("/platform/hospitals")) return { ok: true, status: 200, json: async () => ([{ id: 1001, code: "CITYCARE", name: "City Care Hospital", city: "Pune", lifecycleStatus: "ACTIVE", onboardingStatus: "PENDING", userCount: 5, adminUsername: "admin1", createdAt: "2026-11-12T10:00:00Z" }]) } as Response;
      return { ok: true, status: 200, json: async () => ({}) } as Response;
    });
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><PlatformDashboardPage /></QueryClientProvider></MemoryRouter></Provider>);
    expect(await screen.findByTestId("tile-total")).toBeInTheDocument();
    expect(await screen.findByTestId("hospital-row-1001")).toBeInTheDocument();
    expect(screen.getByText("CITYCARE")).toBeInTheDocument();
  });
});

describe("OnboardingWizard step navigation", () => {
  it("navigates steps", async () => {
    const user = userEvent.setup();
    persistToken(makeJwt({ sub: "admin", roles: ["admin"], unit: 1001, exp: Math.floor(Date.now()/1000)+3600, hname: "City Care", hcode: "CITY" }));
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url: RequestInfo | URL, init?: RequestInit) => {
      const u = String(url);
      if (u.includes("/hospitals/current") && (!init || init.method === undefined || init.method === "GET")) return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", city: "Pune", lifecycleStatus: "ACTIVE", onboardingStatus: "PENDING", onboardingStep: 0 }) } as unknown as Response;
      if (u.includes("/masters/unitmaster")) return { ok: false, status: 404, text: async () => "not found", json: async () => ({}) } as unknown as Response;
      if (u.includes("/masters/departmentmaster")) return { ok: true, status: 200, json: async () => ([]), text: async () => "[]" } as unknown as Response;
      if (u.includes("/roles")) return { ok: true, status: 200, json: async () => ([]), text: async () => "[]" } as unknown as Response;
      return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", lifecycleStatus: "ACTIVE", onboardingStatus: "IN_PROGRESS", onboardingStep: 1 }), text: async () => JSON.stringify({ id: 1001, code: "CITY" }) } as unknown as Response;
    });
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><OnboardingWizard /></QueryClientProvider></MemoryRouter></Provider>);
    expect(await screen.findByText(/Hospital Onboarding/)).toBeInTheDocument();
    // step 0 -> click Skip to go to step 1
    const skip = await screen.findByRole("button", { name: /skip/i });
    await user.click(skip);
    await waitFor(() => expect(screen.getByText("Use standard set")).toBeInTheDocument());
  });
});

describe("OnboardingWizard departments isclinical and skip", () => {
  it("sends isclinical and skips existing codes", async () => {
    const user = userEvent.setup();
    persistToken(makeJwt({ sub: "admin", roles: ["admin"], unit: 1001, exp: Math.floor(Date.now()/1000)+3600, hname: "City Care", hcode: "CITY" }));
    const posted: Record<string, unknown>[] = [];
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url: RequestInfo | URL, init?: RequestInit) => {
      const u = String(url);
      const method = (init?.method ?? "GET").toUpperCase();
      if (u.includes("/hospitals/current") && method === "GET") return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", city: "Pune", lifecycleStatus: "ACTIVE", onboardingStatus: "PENDING", onboardingStep: 1 }), text: async () => JSON.stringify({ id: 1001, code: "CITY", name: "City Care", onboardingStep: 1 }) } as unknown as Response;
      if (u.includes("/masters/departmentmaster") && method === "GET") return { ok: true, status: 200, json: async () => ([{ code: "GENMED", description: "General Medicine" }]), text: async () => JSON.stringify([{ code: "GENMED", description: "General Medicine" }]) } as unknown as Response;
      if (u.includes("/masters/departmentmaster") && method === "POST") {
        const body = JSON.parse(String(init?.body ?? "{}"));
        posted.push(body);
        return { ok: true, status: 201, json: async () => body, text: async () => JSON.stringify(body) } as unknown as Response;
      }
      if (u.includes("/roles")) return { ok: true, status: 200, json: async () => ([]), text: async () => "[]" } as unknown as Response;
      if (u.includes("/hospitals/current/onboarding") && method === "PUT") return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", onboardingStep: 2 }), text: async () => JSON.stringify({ id: 1001 }) } as unknown as Response;
      return { ok: true, status: 200, json: async () => ({}), text: async () => "{}" } as unknown as Response;
    });
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><OnboardingWizard /></QueryClientProvider></MemoryRouter></Provider>);
    expect(await screen.findByText("Departments")).toBeInTheDocument();
    // existing dept listed
    expect(await screen.findByText("GENMED")).toBeInTheDocument();
    // add two rows: one duplicate, one new
    await user.click(screen.getByRole("button", { name: /add row/i }));
    await user.click(screen.getByRole("button", { name: /add row/i }));
    const codeInputs = screen.getAllByPlaceholderText("Code");
    expect(codeInputs.length).toBe(2);
    await user.type(codeInputs[0], "GENMED");
    await user.type(codeInputs[1], "NEWDEPT");
    const descInputs = screen.getAllByPlaceholderText("Description");
    await user.type(descInputs[1], "New Dept");
    // toggle clinical for NEWDEPT row
    const clinicalLabels = screen.getAllByText("Clinical");
    // second row's checkbox is clinicalLabels[1]; click it
    await user.click(clinicalLabels[1]);
    await user.click(screen.getByRole("button", { name: /save & continue/i }));
    await waitFor(() => expect(posted.length).toBe(1), { timeout: 2000 });
    expect(posted[0].code).toBe("NEWDEPT");
    expect((posted[0] as Record<string, unknown>).isclinical).toBe(true);
    expect((posted[0] as Record<string, unknown>).clinical).toBeUndefined();
    expect((posted[0] as Record<string, unknown>).status).toBe(true);
  });
});

describe("OnboardingWizard stays on step on failure", () => {
  it("shows error and does not advance when save fails", async () => {
    const user = userEvent.setup();
    persistToken(makeJwt({ sub: "admin", roles: ["admin"], unit: 1001, exp: Math.floor(Date.now()/1000)+3600, hname: "City Care", hcode: "CITY" }));
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url: RequestInfo | URL, init?: RequestInit) => {
      const u = String(url);
      const method = (init?.method ?? "GET").toUpperCase();
      if (u.includes("/hospitals/current") && method === "GET") return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", onboardingStep: 1 }), text: async () => JSON.stringify({ id: 1001, code: "CITY" }) } as unknown as Response;
      if (u.includes("/masters/departmentmaster") && method === "GET") return { ok: true, status: 200, json: async () => ([]), text: async () => "[]" } as unknown as Response;
      if (u.includes("/masters/departmentmaster") && method === "POST") {
        return { ok: false, status: 400, json: async () => ({ code: "ERR", message: "Department code already exists" }), text: async () => JSON.stringify({ code: "ERR", message: "Department code already exists" }) } as unknown as Response;
      }
      if (u.includes("/roles")) return { ok: true, status: 200, json: async () => ([]), text: async () => "[]" } as unknown as Response;
      if (u.includes("/hospitals/current/onboarding")) return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", onboardingStep: 2 }), text: async () => "{}" } as unknown as Response;
      return { ok: true, status: 200, json: async () => ({}), text: async () => "{}" } as unknown as Response;
    });
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><OnboardingWizard /></QueryClientProvider></MemoryRouter></Provider>);
    expect(await screen.findByText("Departments")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: /add row/i }));
    const codeInput = screen.getByPlaceholderText("Code");
    await user.type(codeInput, "FAILDEPT");
    await user.type(screen.getByPlaceholderText("Description"), "Fail");
    await user.click(screen.getByRole("button", { name: /save & continue/i }));
    await waitFor(() => expect(screen.getByText(/Department code already exists/)).toBeInTheDocument(), { timeout: 2000 });
    // still on Departments step, not advanced to Doctors
    expect(screen.getByText("Departments")).toBeInTheDocument();
    expect(screen.queryByText("Doctors (optional)")).not.toBeInTheDocument();
  });
});

describe("RegisterHospitalPage server error", () => {
  it("shows server message on 400", async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, "fetch").mockImplementation(async () => ({ ok: false, status: 400, text: async () => JSON.stringify({ code: "IAM010", message: "Hospital code already exists" }), json: async () => ({ code: "IAM010", message: "Hospital code already exists" }) } as unknown as Response));
    const { container } = render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><RegisterHospitalPage /></QueryClientProvider></MemoryRouter></Provider>);
    const get = (id: string) => {
      const el = container.querySelector(`#${id}`) as HTMLInputElement | null;
      if (!el) throw new Error(`missing #${id}`);
      return el;
    };
    await user.type(get("hospitalName"), "City Care");
    await user.type(get("contactNo"), "9876543210");
    await user.type(get("email"), "city@example.com");
    await user.type(get("adminFullName"), "Admin User");
    await user.type(get("adminUsername"), "cityadmin");
    await user.type(get("adminPassword"), "password123");
    await user.click(screen.getByRole("button", { name: /register hospital/i }));
    expect(await screen.findByText(/Hospital code already exists/)).toBeInTheDocument();
  });
});

describe("OnboardingWizard staff role lookup", () => {
  it("uses { id, code } and sends roleIds", async () => {
    const user = userEvent.setup();
    persistToken(makeJwt({ sub: "admin", roles: ["admin"], unit: 1001, exp: Math.floor(Date.now()/1000)+3600, hname: "City Care", hcode: "CITY" }));
    const postedUsers: Record<string, unknown>[] = [];
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url: RequestInfo | URL, init?: RequestInit) => {
      const u = String(url);
      const method = (init?.method ?? "GET").toUpperCase();
      if (u.includes("/hospitals/current") && method === "GET") return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", onboardingStep: 3 }), text: async () => JSON.stringify({ id: 1001, code: "CITY", onboardingStep: 3 }) } as unknown as Response;
      if (u.includes("/masters/departmentmaster")) return { ok: true, status: 200, json: async () => ([]), text: async () => "[]" } as unknown as Response;
      if (u.includes("/masters/doctor")) return { ok: true, status: 200, json: async () => ([]), text: async () => "[]" } as unknown as Response;
      if (u.includes("/api/v1/roles") && method === "GET") return { ok: true, status: 200, json: async () => ([{ id: 5, code: "admin", description: "Admin" }, { id: 6, code: "staff", description: "Staff" }]), text: async () => JSON.stringify([{ id: 5, code: "admin" }]) } as unknown as Response;
      if (u.includes("/api/v1/users") && method === "POST") {
        const body = JSON.parse(String(init?.body ?? "{}"));
        postedUsers.push(body);
        return { ok: true, status: 201, json: async () => ({}), text: async () => "{}" } as unknown as Response;
      }
      if (u.includes("/hospitals/current/onboarding")) return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", onboardingStep: 4 }), text: async () => "{}" } as unknown as Response;
      return { ok: true, status: 200, json: async () => ({}), text: async () => "{}" } as unknown as Response;
    });
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><OnboardingWizard /></QueryClientProvider></MemoryRouter></Provider>);
    expect(await screen.findByText("Staff users (optional)")).toBeInTheDocument();
    // staff row exists via initial state
    const usernameInput = screen.getByPlaceholderText("Username");
    await user.type(usernameInput, "newstaff");
    await user.type(screen.getByPlaceholderText("Password"), "password123");
    // role defaults to staff (id 6)
    await user.click(screen.getByRole("button", { name: /save & continue/i }));
    await waitFor(() => expect(postedUsers.length).toBe(1), { timeout: 2000 });
    expect(postedUsers[0].roleIds).toEqual([6]);
    expect((postedUsers[0] as Record<string, unknown>).unitId).toBe(1001);
  });
});

describe("country-specific hospital fields", () => {
  it("every country's rules accept their own example within the length cap", () => {
    const broken = COUNTRIES.flatMap((country) =>
      COUNTRY_FIELDS.filter((field) => {
        const { pattern, maxLength, hint } = fieldRules(country)[field];
        const example = hint.startsWith("Example: ") ? hint.slice(9) : null;
        return !(maxLength > 0) || (example !== null && (example.length > maxLength || !new RegExp(`^(?:${pattern})$`).test(example)));
      }).map((field) => `${country} ${field}`),
    );
    expect(COUNTRIES).toContain("India");
    expect(broken).toEqual([]);
  });

  it("checks registration, contact and postal code against the selected country", () => {
    const rejected = (values: Record<string, string>) => {
      const parsed = registerHospitalSchema.safeParse({
        hospitalName: "H", contactNo: "9876543210", email: "a@b.com", adminFullName: "A", adminUsername: "adm", adminPassword: "password1", ...values,
      });
      return parsed.success ? [] : parsed.error.issues.map((i) => i.path[0]);
    };
    expect(rejected({ country: "India", registrationNo: " in0123456789 ", pincode: "110034" })).toEqual([]);
    expect(rejected({ country: "India", registrationNo: "123456789012345678" })).toEqual(["registrationNo"]);
    // Trunk 0 kept: the 10-digit cap would otherwise store a landline without its last digit.
    expect(rejected({ country: "India", contactNo: "0141234567" })).toEqual(["contactNo"]);
    expect(rejected({ country: "United States", registrationNo: "IN0123456789", contactNo: "2125550123", pincode: "110034" })).toEqual(["registrationNo", "pincode"]);
    // No published national format: any licence number, capped at 30.
    expect(rejected({ country: "United Arab Emirates", contactNo: "41234567", registrationNo: "DHA-F-0001234" })).toEqual([]);
    expect(rejected({ country: "United Arab Emirates", contactNo: "41234567", registrationNo: "9".repeat(31) })).toEqual(["registrationNo"]);
    expect(rejected({ bedCapacity: "100000", city: "x".repeat(101) })).toEqual(["bedCapacity", "city"]);
  });

  it("stops typing at the country's limit and re-checks when the country changes", async () => {
    const user = userEvent.setup();
    const { container } = render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><RegisterHospitalPage /></QueryClientProvider></MemoryRouter></Provider>);
    const reg = container.querySelector("#registrationNo") as HTMLInputElement;
    const country = container.querySelector("#country") as HTMLSelectElement;
    expect(country.value).toBe("India");
    await user.type(reg, "9".repeat(20));
    expect(reg.value).toHaveLength(12);
    // The browser's own "required" check blocks the submit until these are filled.
    for (const [id, value] of Object.entries({
      hospitalName: "City Care", contactNo: "9876543210", email: "city@example.com", adminFullName: "Admin User", adminUsername: "cityadmin", adminPassword: "password123",
    })) await user.type(container.querySelector(`#${id}`)!, value);
    await user.click(screen.getByRole("button", { name: /register hospital/i }));
    expect(await screen.findByText("Not valid for India. HFR ID: IN + 10 digits")).toBeInTheDocument();
    await user.selectOptions(country, "United States");
    expect(await screen.findByText("Not valid for United States. NPI: 10 digits")).toBeInTheDocument();
    expect(reg.maxLength).toBe(10);
    await user.selectOptions(country, "United Arab Emirates");
    await waitFor(() => expect(screen.queryByText(/Not valid for .*NPI/)).not.toBeInTheDocument());
  });
});

describe("OnboardingWizard hospital profile", () => {
  async function saveProfile(stored: Record<string, unknown>, fix?: { from: string; to: string }) {
    const user = userEvent.setup();
    persistToken(makeJwt({ sub: "admin", roles: ["admin"], unit: 1001, exp: Math.floor(Date.now()/1000)+3600 }));
    const sent: { url: string; body: Record<string, unknown> }[] = [];
    const hospital = { id: 1001, code: "CITY", name: "City Care", onboardingStep: 0, ...stored };
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url: RequestInfo | URL, init?: RequestInit) => {
      const u = String(url);
      if (init?.method === "PUT") sent.push({ url: u, body: JSON.parse(String(init.body)) });
      const body = u.includes("/masters/departmentmaster") || u.includes("/roles") ? [] : hospital;
      return { ok: true, status: 200, json: async () => body, text: async () => JSON.stringify(body) } as unknown as Response;
    });
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><OnboardingWizard /></QueryClientProvider></MemoryRouter></Provider>);
    const save = await screen.findByRole("button", { name: /save & continue/i });
    await user.click(save);
    if (fix) {
      expect(await screen.findByText(/^Not valid for/)).toBeInTheDocument();
      expect(sent).toEqual([]);
      const input = screen.getByDisplayValue(fix.from);
      await user.clear(input);
      await user.type(input, fix.to);
      await user.click(save);
    }
    await waitFor(() => expect(sent.some((r) => r.url.includes("/onboarding"))).toBe(true), { timeout: 2000 });
    return {
      hospital: sent.find((r) => r.url.endsWith("/hospitals/current"))!.body,
      unit: sent.find((r) => r.url.includes("/masters/unitmaster"))!.body,
    };
  }

  it("blocks a value that breaks the country's format, then saves it normalised", async () => {
    const { hospital } = await saveProfile(
      { country: "india", registrationNo: "REG123", contactNo: "9876543210" },
      { from: "REG123", to: "in0123456789" },
    );
    expect(hospital).toMatchObject({ country: "India", registrationNo: "IN0123456789" });
  });

  it("does not blank an old free-text country it cannot match", async () => {
    const { hospital, unit } = await saveProfile({ country: "Bharat" });
    expect(hospital.country).toBeUndefined();
    expect(unit.country).toBe("Bharat");
  });
});
