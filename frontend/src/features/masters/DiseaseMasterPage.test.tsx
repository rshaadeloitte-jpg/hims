import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { DiseaseMasterPage } from "./DiseaseMasterPage";

const roles = vi.hoisted(() => ({ current: ["doctor"] }));
vi.mock("../auth/session", () => ({ getSessionClaims: () => ({ username: "u", roles: roles.current }) }));

const fetchMock = vi.fn();
const json = (body: unknown) => new Response(JSON.stringify(body), { status: 200 });

beforeEach(() => {
  roles.current = ["doctor"];
  fetchMock.mockReset().mockImplementation(async (url: string, init?: RequestInit) => {
    if (init?.method === "PUT") return new Response(null, { status: 204 });
    if (url.includes("/search")) return json([{ codingSystem: "ICD10", code: "E11.9", title: "Type 2 diabetes mellitus", selectable: true }]);
    if (url.includes("/complaints")) return json([{ complaintId: 5, code: "FATIGUE", description: "Fatigue", diseaseCode: "E11", reviewed: false }]);
    return json([{ id: 5, description: "Fatigue" }, { id: 6, description: "Fever" }]);
  });
  vi.stubGlobal("fetch", fetchMock);
});

async function openDisease() {
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <DiseaseMasterPage />
    </QueryClientProvider>,
  );
  await userEvent.click(await screen.findByRole("button", { name: "Complaints for E11.9" }));
  await screen.findByText("Starter, needs clinical review");
}

describe("DiseaseMasterPage", () => {
  it("confirms an inherited complaint on the code that holds it", async () => {
    await openDisease();
    await userEvent.click(screen.getByRole("button", { name: "Confirm Fatigue" }));
    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith("/api/v1/masters/diseases/ICD10/E11/complaints/5", { method: "PUT" }));
  });

  it("adds a new complaint on the selected code", async () => {
    await openDisease();
    await userEvent.selectOptions(await screen.findByLabelText("Add complaint"), await screen.findByRole("option", { name: "Fever" }));
    await userEvent.click(screen.getByRole("button", { name: "Add" }));
    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith("/api/v1/masters/diseases/ICD10/E11.9/complaints/6", { method: "PUT" }));
  });

  it("is read-only for other roles", async () => {
    roles.current = ["nurse"];
    await openDisease();
    expect(screen.queryByRole("button", { name: "Confirm Fatigue" })).toBeNull();
    expect(screen.queryByLabelText("Add complaint")).toBeNull();
  });
});
