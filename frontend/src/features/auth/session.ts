/**
 * Single source of truth for authentication tokens and session validity.
 */

/** Fired when a request or the idle check meets an expired token; RequireAuth then shows the sign-in page. */
export const SESSION_EXPIRED_EVENT = 'session-expired';

export interface SessionClaims {
  username: string;
  name?: string;
  roles: string[];
  unitId?: number;
  hospitalName?: string;
  hospitalCode?: string;
  actingAs?: string;
}

export function decodeJwtPayload(token: string): Record<string, unknown> | null {
  try {
    const parts = token.split('.');
    if (parts.length < 2) return null;
    const segment = parts[1];
    if (!segment) return null;
    let base64 = segment.replace(/-/g, '+').replace(/_/g, '/');
    const pad = base64.length % 4;
    if (pad) {
      base64 += '='.repeat(4 - pad);
    }
    const json = atob(base64);
    const parsed = JSON.parse(json);
    if (typeof parsed === 'object' && parsed !== null && !Array.isArray(parsed)) {
      return parsed as Record<string, unknown>;
    }
    return null;
  } catch {
    return null;
  }
}

/**
 * Reads the access token from storage / cookies in the same priority order
 * as features/auth/queries.ts:
 * 1. localStorage ("access_token" ?? "auth_token")
 * 2. sessionStorage ("access_token" ?? "auth_token")
 * 3. document.cookie ("access_token")
 */
export function getAccessToken(): string | null {
  try {
    const fromLocal = localStorage.getItem('access_token') ?? localStorage.getItem('auth_token');
    if (fromLocal) return fromLocal;
    const fromSession = sessionStorage.getItem('access_token') ?? sessionStorage.getItem('auth_token');
    if (fromSession) return fromSession;
    const m = document.cookie.match(/(?:^|;\s*)access_token=([^;]+)/);
    if (m) return decodeURIComponent(m[1]);
  } catch {
    /* storage unavailable */
  }
  return null;
}

/**
 * Returns false when:
 * - there is no token
 * - the JWT cannot be decoded
 * - it has no `exp` claim (or invalid exp)
 * - its `exp` is in the past
 */
export function isSessionValid(): boolean {
  const token = getAccessToken();
  if (!token || typeof token !== 'string' || token.trim() === '') {
    return false;
  }

  const payload = decodeJwtPayload(token);
  if (!payload) {
    return false;
  }

  if (typeof payload.exp !== 'number' || !Number.isFinite(payload.exp)) {
    return false;
  }

  const nowSeconds = Date.now() / 1000;
  if (payload.exp <= nowSeconds) {
    return false;
  }

  return true;
}

export function getSessionClaims(): SessionClaims | null {
  const token = getAccessToken();
  if (!token) return null;
  const payload = decodeJwtPayload(token);
  if (!payload) return null;
  const username = (payload.sub as string) || (payload.preferred_username as string) || "";
  if (!username) return null;
  const rolesRaw = payload.roles;
  const roles: string[] = Array.isArray(rolesRaw) ? (rolesRaw as string[]).map(String) : typeof rolesRaw === "string" ? [rolesRaw] : typeof payload.role === "string" ? [payload.role as string] : [];
  // roles may also be under "role" singular or roles array; normalize lower
  const unitVal = payload.unit ?? payload.unitId;
  const unitId = typeof unitVal === "number" && Number.isFinite(unitVal) ? unitVal : undefined;
  const hospitalName = typeof payload.hname === "string" ? (payload.hname as string) : typeof payload.hospitalName === "string" ? (payload.hospitalName as string) : undefined;
  const hospitalCode = typeof payload.hcode === "string" ? (payload.hcode as string) : typeof payload.hospitalCode === "string" ? (payload.hospitalCode as string) : undefined;
  const actingAs = typeof payload.act === "string" ? (payload.act as string) : undefined;
  const name = typeof payload.name === "string" ? (payload.name as string) : typeof payload.fullName === "string" ? (payload.fullName as string) : undefined;
  return { username: String(username), name, roles, unitId, hospitalName, hospitalCode, actingAs };
}

export function isSuperAdmin(): boolean {
  const claims = getSessionClaims();
  if (!claims) return false;
  return claims.roles.some((r) => r.toLowerCase() === "superadmin");
}

export function isHospitalAdmin(): boolean {
  const claims = getSessionClaims();
  if (!claims) return false;
  return claims.roles.some((r) => r.toLowerCase() === "admin");
}

export function currentUnitId(): number | undefined {
  return getSessionClaims()?.unitId;
}

export function enterHospital(token: string): void {
  try {
    const current = getAccessToken();
    if (current) localStorage.setItem("platform_token", current);
  } catch { /* ignore */ }
  persistToken(token);
}

export function exitHospital(): void {
  try {
    const platform = localStorage.getItem("platform_token");
    if (platform) {
      persistToken(platform);
    } else {
      clearSession();
      return;
    }
  } catch { /* ignore */ }
  try { localStorage.removeItem("platform_token"); } catch { /* ignore */ }
}

/**
 * Clears authentication tokens from localStorage, sessionStorage, and cookies.
 */
export function clearSession(): void {
  try {
    localStorage.removeItem('access_token');
    localStorage.removeItem('auth_token');
    localStorage.removeItem('refresh_token');
    localStorage.removeItem('platform_token');
  } catch {
    /* ignore */
  }
  try {
    sessionStorage.removeItem('access_token');
    sessionStorage.removeItem('auth_token');
    sessionStorage.removeItem('refresh_token');
  } catch {
    /* ignore */
  }
  try {
    document.cookie = 'access_token=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT; SameSite=Lax';
    document.cookie = 'auth_token=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT; SameSite=Lax';
  } catch {
    /* ignore */
  }
}

/**
 * Persists the access token to localStorage, sessionStorage, and cookie.
 */
export function persistToken(token: string): void {
  try {
    localStorage.setItem('access_token', token);
  } catch {
    /* ignore */
  }
  try {
    sessionStorage.setItem('access_token', token);
  } catch {
    /* ignore */
  }
  try {
    document.cookie = `access_token=${encodeURIComponent(token)}; path=/; SameSite=Lax`;
  } catch {
    /* ignore */
  }
}
