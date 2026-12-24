import { useMemo } from "react";
import {
  clearSession,
  decodeJwtPayload,
  getAccessToken,
  getSessionClaims,
  isSessionValid,
} from "../../features/auth/session";

export interface CurrentUser {
  name: string;
  username: string;
  role: string;
  roles: string[];
  unitId?: number;
  hospitalName?: string;
  hospitalCode?: string;
  actingAs?: string;
  email: string;
  initials: string;
  authenticated: boolean;
}

function initialsOf(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "U";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

function roleLabel(roles: string[]): string {
  const lower = roles.map((r) => r.toLowerCase());
  if (lower.includes("superadmin")) return "Super Admin";
  if (lower.includes("admin")) return "Hospital Admin";
  if (roles.length > 0) return roles[0];
  return "Staff";
}

/**
 * Best-effort current-user resolver.
 * - Decodes `access_token` JWT claims if the session is valid.
 * - Falls back to a harmless guest default (authenticated: false) when signed out.
 */
export function useCurrentUser(): CurrentUser {
  return useMemo(() => {
    try {
      if (isSessionValid()) {
        const claims = getSessionClaims();
        if (claims) {
          const rawPayload = decodeJwtPayload(getAccessToken() ?? "") ?? {};
          const name =
            claims.name ||
            (rawPayload["fullName"] as string) ||
            claims.username ||
            "HIMS User";
          const roles = claims.roles.length > 0 ? claims.roles : ["Staff"];
          const role = roleLabel(roles);
          const email = (rawPayload["email"] as string) || "";
          return {
            name: String(name),
            username: String(claims.username),
            role: String(role),
            roles,
            unitId: claims.unitId,
            hospitalName: claims.hospitalName,
            hospitalCode: claims.hospitalCode,
            actingAs: claims.actingAs,
            email: String(email),
            initials: initialsOf(String(name)),
            authenticated: true,
          };
        }
        const token = getAccessToken();
        if (token) {
          const claims2 = decodeJwtPayload(token);
          if (claims2) {
            const name =
              (claims2["name"] as string) ||
              (claims2["fullName"] as string) ||
              (claims2["preferred_username"] as string) ||
              (claims2["sub"] as string) ||
              "HIMS User";
            const rolesArr = Array.isArray(claims2["roles"]) ? (claims2["roles"] as string[]) : [];
            const role = rolesArr.length ? roleLabel(rolesArr.map(String)) : String((claims2["role"] as string) || "Staff");
            const email = (claims2["email"] as string) || "";
            const username =
              (claims2["preferred_username"] as string) ||
              (claims2["sub"] as string) ||
              name;
            return {
              name: String(name),
              username: String(username),
              role: String(role),
              roles: rolesArr.map(String),
              email: String(email),
              initials: initialsOf(String(name)),
              authenticated: true,
            };
          }
        }
      }
    } catch {
      /* storage unavailable (SSR/tests) — fall through to harmless default */
    }
    return {
      name: "Demo User",
      username: "demo",
      role: "Guest",
      roles: [],
      email: "",
      initials: "DU",
      authenticated: false,
    };
  }, []);
}

export function signOut(navigate?: (path: string) => void) {
  const token = getAccessToken();
  if (token) {
    // End the session on the server too; signing out must work even when this call fails.
    void fetch("/api/v1/auth/logout", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}` },
      keepalive: true,
    }).catch(() => undefined);
  }
  clearSession();
  if (navigate) {
    navigate("/auth/login");
  } else {
    window.location.href = "/auth/login";
  }
}
