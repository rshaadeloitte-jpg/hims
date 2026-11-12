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
      if (u.includes("/hospitals/current") && (!init || init.method === undefined || init.method === "GET")) return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", city: "Pune", lifecycleStatus: "ACTIVE", onboardingStatus: "PENDING", onboardingStep: 0 }) } as Response;
      if (u.includes("/masters/unitmaster")) return { ok: false, status: 404, text: async () => "not found", json: async () => ({}) } as unknown as Response;
      if (u.includes("/masters/departmentmaster")) return { ok: true, status: 200, json: async () => ([]) } as Response;
      if (u.includes("/roles")) return { ok: true, status: 200, json: async () => ([]) } as Response;
      return { ok: true, status: 200, json: async () => ({ id: 1001, code: "CITY", name: "City Care", lifecycleStatus: "ACTIVE", onboardingStatus: "IN_PROGRESS", onboardingStep: 1 }) } as Response;
    });
    render(<Provider><MemoryRouter><QueryClientProvider client={qc()}><OnboardingWizard /></QueryClientProvider></MemoryRouter></Provider>);
    expect(await screen.findByText(/Hospital Onboarding/)).toBeInTheDocument();
    // step 0 -> click Skip to go to step 1
    const skip = await screen.findByRole("button", { name: /skip/i });
    await user.click(skip);
    await waitFor(() => expect(screen.getByText("Use standard set")).toBeInTheDocument());
  });
});
