import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { getAccessToken } from "../auth/session";
import type { HospitalView, PlatformSummary, RegisterHospitalRequest, RegisterHospitalResponse } from "./types";
import type { LoginResponse } from "../auth/types";

const DEV_BASIC_ENABLED: boolean =
  import.meta.env.DEV && import.meta.env.VITE_ENABLE_DEV_BASIC !== "false";
const DEV_USERNAME: string = import.meta.env.DEV
  ? (import.meta.env.VITE_API_USERNAME ?? "devops")
  : "";
const DEV_PASSWORD: string = import.meta.env.DEV
  ? (import.meta.env.VITE_API_PASSWORD ?? "devops-dev-only")
  : "";

function authHeader(): string | undefined {
  if (DEV_BASIC_ENABLED) return `Basic ${btoa(`${DEV_USERNAME}:${DEV_PASSWORD}`)}`;
  const token = getAccessToken();
  if (token) return `Bearer ${token}`;
  return undefined;
}

export async function api<T>(url: string, opts?: RequestInit): Promise<T> {
  const headers: Record<string, string> = { "Content-Type": "application/json" };
  const auth = authHeader();
  if (auth) headers["Authorization"] = auth;
  const merged = { ...headers, ...(opts?.headers as Record<string, string> | undefined) };
  const res = await fetch(url, { ...opts, headers: merged });
  if (!res.ok) {
    let text = "";
    try { text = await res.text(); } catch { text = res.statusText; }
    let body: unknown = null;
    try { body = text ? JSON.parse(text) : null; } catch { body = null; }
    const b = (body ?? {}) as Record<string, unknown>;
    const message = typeof b.message === "string" && b.message.length > 0 ? (b.message as string) : text || res.statusText || `Request failed with status ${res.status}`;
    const code = typeof b.code === "string" ? (b.code as string) : typeof b.errorCode === "string" ? (b.errorCode as string) : `HTTP_${res.status}`;
    const err = new Error(message) as Error & { code?: string; status?: number };
    (err as unknown as Record<string, unknown>).code = code;
    (err as unknown as Record<string, unknown>).status = res.status;
    throw err;
  }
  return res.json() as Promise<T>;
}

export type PlatformHospitalRow = HospitalView & { userCount?: number | null; adminUsername?: string | null };

export function usePlatformSummary() {
  return useQuery<PlatformSummary>({
    queryKey: ["platform-summary"],
    queryFn: () => api("/api/v1/platform/summary"),
  });
}

export function usePlatformHospitals(params?: { search?: string; lifecycleStatus?: string }) {
  return useQuery<PlatformHospitalRow[]>({
    queryKey: ["platform-hospitals", params],
    queryFn: () => {
      const qs = new URLSearchParams();
      if (params?.search) qs.set("search", params.search);
      if (params?.lifecycleStatus) qs.set("lifecycleStatus", params.lifecycleStatus);
      const suffix = qs.toString() ? `?${qs.toString()}` : "";
      return api<PlatformHospitalRow[]>(`/api/v1/platform/hospitals${suffix}`);
    },
  });
}

export function useCreateHospital() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: RegisterHospitalRequest) =>
      api<HospitalView>("/api/v1/platform/hospitals", { method: "POST", body: JSON.stringify(payload) }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["platform-hospitals"] }),
  });
}

export function useUpdateHospitalStatus() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (data: { id: number; lifecycleStatus: string }) =>
      api<HospitalView>(`/api/v1/platform/hospitals/${data.id}/status`, {
        method: "PUT",
        body: JSON.stringify({ lifecycleStatus: data.lifecycleStatus }),
      }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["platform-hospitals"] }),
  });
}

export function useEnterHospital() {
  return useMutation({
    mutationFn: (id: number) =>
      api<LoginResponse>(`/api/v1/platform/hospitals/${id}/access`, { method: "POST" }),
  });
}

export function useRegisterHospital() {
  return useMutation({
    mutationFn: (payload: RegisterHospitalRequest) =>
      api<RegisterHospitalResponse>("/api/v1/hospitals/register", { method: "POST", body: JSON.stringify(payload) }),
  });
}

export function useCurrentHospital() {
  return useQuery<HospitalView>({
    queryKey: ["hospital-current"],
    queryFn: () => api("/api/v1/hospitals/current"),
  });
}

export function useUpdateCurrentHospital() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: Record<string, unknown>) =>
      api<HospitalView>("/api/v1/hospitals/current", { method: "PUT", body: JSON.stringify(payload) }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["hospital-current"] }),
  });
}

export function useUpdateOnboarding() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (data: { step: number; completed: boolean }) =>
      api<HospitalView>("/api/v1/hospitals/current/onboarding", {
        method: "PUT",
        body: JSON.stringify(data),
      }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["hospital-current"] }),
  });
}
