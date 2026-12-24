import { renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { IDLE_LIMIT_MS, useIdleLogout } from "./useIdleLogout";

const signOut = vi.hoisted(() => vi.fn());
vi.mock("../../components/layout/useCurrentUser", () => ({ signOut }));

describe("useIdleLogout", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    signOut.mockClear();
  });
  afterEach(() => vi.useRealTimers());

  it("signs out after the idle limit", () => {
    renderHook(() => useIdleLogout());
    vi.advanceTimersByTime(IDLE_LIMIT_MS - 15_000);
    expect(signOut).not.toHaveBeenCalled();
    vi.advanceTimersByTime(15_000);
    expect(signOut).toHaveBeenCalled();
  });

  it("input restarts the clock", () => {
    renderHook(() => useIdleLogout());
    vi.advanceTimersByTime(IDLE_LIMIT_MS - 30_000);
    window.dispatchEvent(new Event("keydown"));
    vi.advanceTimersByTime(IDLE_LIMIT_MS - 30_000);
    expect(signOut).not.toHaveBeenCalled();
  });
});
