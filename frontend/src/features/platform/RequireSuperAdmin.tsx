import type { ReactNode } from "react";
import { Navigate } from "react-router-dom";
import { isSuperAdmin } from "../auth/session";

export function RequireSuperAdmin({ children }: { children: ReactNode }) {
  if (!isSuperAdmin()) return <Navigate to="/" replace />;
  return <>{children}</>;
}
