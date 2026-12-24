import { useEffect, useReducer, type ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { clearSession, isSessionValid, SESSION_EXPIRED_EVENT } from './session';
import { useIdleLogout } from './useIdleLogout';

export interface RequireAuthProps {
  children: ReactNode;
}

export function RequireAuth({ children }: RequireAuthProps) {
  const location = useLocation();
  useIdleLogout();
  // A page that stays open does not re-render by itself when its token expires.
  const [, recheck] = useReducer((n: number) => n + 1, 0);
  useEffect(() => {
    window.addEventListener(SESSION_EXPIRED_EVENT, recheck);
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, recheck);
  }, []);

  if (!isSessionValid()) {
    clearSession();
    return <Navigate to="/auth/login" replace state={{ from: location }} />;
  }

  return <>{children}</>;
}
