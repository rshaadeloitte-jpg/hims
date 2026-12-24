import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError } from "../../api/client";

/**
 * M39 Commons — TanStack Query hooks for the commons API.
 *
 * Endpoints (reference-service CommonsController, :8081):
 *   PUT    /api/v1/commons/config        — set app/unit config key-value
 *   GET    /api/v1/commons/config        — list configs (optional unitId)
 *   GET    /api/v1/commons/config/{key}  — get single config
 *   POST   /api/v1/commons/audit         — record audit entry
 *   GET    /api/v1/commons/audit/by-entity?entityType=&entityId=
 *   GET    /api/v1/commons/audit/by-actor/{actorId}
 */

const COMMONS_BASE: string = import.meta.env.VITE_API_BASE ?? "";

export function generateSafeUUID(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

async function commonsJson<T>(url: string, options?: RequestInit): Promise<T> {
  const res = await fetch(url, {
    headers: { Accept: "application/json", "X-Request-ID": generateSafeUUID() },
    ...options,
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({ message: res.statusText }));
    throw new ApiError(res.status, err.errorCode ?? "UNKNOWN", err.message ?? "Request failed");
  }
  if (res.status === 204) return undefined as T;
  return res.json();
}

// ---- Types ----------------------------------------------------------------

export interface AppConfigEntry {
  id?: number;
  unitId?: number | null;
  configKey: string;
  configValue?: string | null;
  description?: string | null;
  status?: boolean;
  addedby?: number;
  addeddatetime?: string;
  updatedby?: number;
  updateddatetime?: string;
}

export interface AuditLogEntry {
  id?: number;
  entityType: string;
  entityId: number;
  action: string;
  actorId?: number | null;
  actorUsername?: string | null;
  diff?: string | null;
  occurredAt?: string;
  status?: boolean;
  addedby?: number;
  addeddatetime?: string;
}

export interface AuditDiffPreview {
  key: string;
  oldValue?: string;
  newValue?: string;
}

// ---- Query keys -----------------------------------------------------------

export const commonsQueryKeys = {
  config: (unitId?: number | null) => ["commons", "config", unitId ?? null] as const,
  configByKey: (key: string, unitId?: number | null) =>
    ["commons", "config", unitId ?? null, key] as const,
  auditByEntity: (entityType: string, entityId: number) =>
    ["commons", "audit", "entity", entityType, entityId] as const,
  auditByActor: (actorId: number) => ["commons", "audit", "actor", actorId] as const,
};

// ---- App config -----------------------------------------------------------

export function useAppConfigList(unitId?: number | null) {
  return useQuery({
    queryKey: commonsQueryKeys.config(unitId),
    queryFn: () =>
      commonsJson<AppConfigEntry[]>(
        `${COMMONS_BASE}/api/v1/commons/config${unitId != null ? `?unitId=${unitId}` : ""}`,
      ),
    staleTime: 30_000,
  });
}

export function useAppConfigByKey(key: string, unitId?: number | null) {
  return useQuery({
    queryKey: commonsQueryKeys.configByKey(key, unitId),
    queryFn: () =>
      commonsJson<{ key: string; value: string }>(
        `${COMMONS_BASE}/api/v1/commons/config/${encodeURIComponent(key)}${unitId != null ? `?unitId=${unitId}` : ""}`,
      ),
    enabled: key.length > 0,
  });
}

export function useSetAppConfig(unitId?: number | null) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { key: string; value?: string; description?: string }) =>
      commonsJson<AppConfigEntry>(`${COMMONS_BASE}/api/v1/commons/config${unitId != null ? `?unitId=${unitId}` : ""}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["commons", "config"] });
    },
  });
}

// ---- Audit trail ----------------------------------------------------------

export function useAuditByEntity(entityType: string, entityId: number) {
  return useQuery({
    queryKey: commonsQueryKeys.auditByEntity(entityType, entityId),
    queryFn: () =>
      commonsJson<AuditLogEntry[]>(
        `${COMMONS_BASE}/api/v1/commons/audit/by-entity?entityType=${encodeURIComponent(entityType)}&entityId=${entityId}`,
      ),
    enabled: entityType.length > 0 && entityId > 0,
    staleTime: 10_000,
  });
}

export function useAuditByActor(actorId: number) {
  return useQuery({
    queryKey: commonsQueryKeys.auditByActor(actorId),
    queryFn: () => commonsJson<AuditLogEntry[]>(`${COMMONS_BASE}/api/v1/commons/audit/by-actor/${actorId}`),
    enabled: actorId > 0,
  });
}

export interface AccessLogEntry {
  id: number;
  occurredAt: string;
  service: string;
  username?: string | null;
  method: string;
  path: string;
  patientId?: number | null;
  status: number;
  remoteIp?: string | null;
}

/** HIPAA access log: who opened which record. Admin only. */
export function useAccessLog(filter: { username?: string; patientId?: number } | null) {
  return useQuery({
    queryKey: ["commons", "audit", "access", filter] as const,
    queryFn: () => {
      const params = new URLSearchParams();
      if (filter?.username) params.set("username", filter.username);
      if (filter?.patientId) params.set("patientId", String(filter.patientId));
      return commonsJson<AccessLogEntry[]>(`${COMMONS_BASE}/api/v1/commons/audit/access?${params}`);
    },
    enabled: filter != null,
  });
}

export function useRecordAudit() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: {
      entityType: string;
      entityId: number;
      action: string;
      actorId?: number;
      actorUsername?: string;
      diff?: Record<string, unknown>;
    }) =>
      commonsJson<AuditLogEntry>(`${COMMONS_BASE}/api/v1/commons/audit`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      }),
    onSuccess: (_, vars) => {
      void queryClient.invalidateQueries({
        queryKey: commonsQueryKeys.auditByEntity(vars.entityType, vars.entityId),
      });
      if (vars.actorId) {
        void queryClient.invalidateQueries({
          queryKey: commonsQueryKeys.auditByActor(vars.actorId),
        });
      }
    },
  });
}
