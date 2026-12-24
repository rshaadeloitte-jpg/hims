import { useEffect } from "react";
import { signOut } from "../../components/layout/useCurrentUser";
import { isSessionValid, SESSION_EXPIRED_EVENT } from "./session";

/** HIPAA automatic logoff, 45 CFR 164.312(a)(2)(iii). */
export const IDLE_LIMIT_MS = 15 * 60 * 1000;
const KEY = "last_activity";
const EVENTS = ["pointerdown", "keydown", "wheel", "touchstart"] as const;

/** Signs out after 15 minutes without input. The time is shared, so work in one tab keeps the others open. */
export function useIdleLogout(): void {
  useEffect(() => {
    const touch = () => localStorage.setItem(KEY, String(Date.now()));
    const check = () => {
      if (Date.now() - Number(localStorage.getItem(KEY)) >= IDLE_LIMIT_MS) signOut();
      else if (!isSessionValid()) window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT));
    };
    touch();
    EVENTS.forEach((e) => window.addEventListener(e, touch, { passive: true }));
    // Timers pause while a laptop sleeps, so also check when the tab is shown again.
    document.addEventListener("visibilitychange", check);
    const timer = window.setInterval(check, 15_000);
    return () => {
      EVENTS.forEach((e) => window.removeEventListener(e, touch));
      document.removeEventListener("visibilitychange", check);
      window.clearInterval(timer);
    };
  }, []);
}
