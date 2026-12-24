import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError, mastersApi } from "../../api/client";
import { getSessionClaims } from "../auth/session";

interface Disease {
  codingSystem: "ICD10" | "ICD11";
  code: string;
  title: string;
  selectable: boolean;
}

interface MappedComplaint {
  complaintId: number;
  code: string;
  description: string;
  /** Code the mapping was made on; a parent code when inherited. */
  diseaseCode: string;
  reviewed: boolean;
}

const BASE = "/api/v1/masters/diseases";
const EDITOR_ROLES = ["admin", "superadmin", "doctor"];

async function call<T>(url: string, method = "GET"): Promise<T> {
  const res = await fetch(url, { method });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new ApiError(res.status, err.errorCode ?? "UNKNOWN", err.message ?? "Request failed");
  }
  return res.status === 204 ? (undefined as T) : res.json();
}

const complaintsUrl = (d: Disease) => `${BASE}/${d.codingSystem}/${encodeURIComponent(d.code)}/complaints`;

export function DiseaseMasterPage() {
  const [input, setInput] = useState("");
  const [q, setQ] = useState("");
  const [system, setSystem] = useState("");
  const [selected, setSelected] = useState<Disease | null>(null);

  const search = useQuery({
    queryKey: ["diseases", q, system],
    queryFn: () => call<Disease[]>(`${BASE}/search?${new URLSearchParams({ q, system, limit: "50" })}`),
  });

  return (
    <div className="page">
      <header className="page-header">
        <div>
          <h1>Diseases &amp; Complaints</h1>
          <p className="muted">Every ICD-10-CM and ICD-11 code, with the complaints patients present with.</p>
        </div>
      </header>

      <section className="card toolbar" aria-label="Search">
        <form
          className="toolbar-row"
          onSubmit={(e) => {
            e.preventDefault();
            setQ(input.trim());
          }}
        >
          <div className="field field--search">
            <label htmlFor="disease-q">Code or disease name</label>
            <input id="disease-q" value={input} onChange={(e) => setInput(e.target.value)} placeholder="E11.9 or dengue" />
          </div>
          <div className="field">
            <label htmlFor="disease-system">Code set</label>
            <select id="disease-system" value={system} onChange={(e) => setSystem(e.target.value)}>
              <option value="">ICD-10 and ICD-11</option>
              <option value="ICD10">ICD-10-CM</option>
              <option value="ICD11">ICD-11</option>
            </select>
          </div>
          <button type="submit" className="btn btn-primary">Search</button>
        </form>
      </section>

      {selected ? <ComplaintPanel key={selected.codingSystem + selected.code} disease={selected} /> : null}

      <section className="card">
        {search.isError ? <p className="alert alert--error" role="alert">{search.error.message}</p> : null}
        {search.isLoading ? <p role="status">Loading…</p> : null}
        {search.data?.length === 0 ? <p className="empty-state">No disease matches.</p> : null}
        {search.data?.length ? (
          <div className="table-wrap"><table className="data-table">
            <thead>
              <tr><th>Code set</th><th>Code</th><th>Disease</th><th>Complaints</th></tr>
            </thead>
            <tbody>
              {search.data.map((d) => (
                <tr key={d.codingSystem + d.code}>
                  <td>{d.codingSystem === "ICD10" ? "ICD-10-CM" : "ICD-11"}</td>
                  <td><code>{d.code}</code></td>
                  <td>{d.title}{d.selectable ? null : <span className="muted"> (category)</span>}</td>
                  <td>
                    <button className="btn btn-secondary btn-sm" onClick={() => setSelected(d)} aria-label={`Complaints for ${d.code}`}>
                      View
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table></div>
        ) : null}
        {search.data?.length === 50 ? <p className="muted">First 50 matches. Narrow the search to see others.</p> : null}
        <p className="muted">
          ICD-10-CM: CDC/NCHS. ICD-11 MMS: World Health Organization, licensed CC BY-ND 3.0 IGO.
        </p>
      </section>
    </div>
  );
}

function ComplaintPanel({ disease }: { disease: Disease }) {
  const queryClient = useQueryClient();
  const [adding, setAdding] = useState("");
  const canEdit = getSessionClaims()?.roles.some((r) => EDITOR_ROLES.includes(r.toLowerCase())) ?? false;
  const url = complaintsUrl(disease);

  const mapped = useQuery({ queryKey: ["disease-complaints", url], queryFn: () => call<MappedComplaint[]>(url) });
  const all = useQuery({
    queryKey: ["complaints"],
    queryFn: () => mastersApi.listAll("complaintmaster", { page: 0, count: 1000 }),
    enabled: canEdit,
  });
  const change = useMutation({
    mutationFn: ({ id, method, code }: { id: number; method: "PUT" | "DELETE"; code: string }) =>
      call<void>(`${complaintsUrl({ ...disease, code })}/${id}`, method),
    onSuccess: () => {
      setAdding("");
      return queryClient.invalidateQueries({ queryKey: ["disease-complaints"] });
    },
  });

  const mappedIds = new Set(mapped.data?.map((m) => m.complaintId));
  const available = (all.data ?? [])
    .filter((c) => c.status !== false && !mappedIds.has(Number(c.id)))
    .sort((a, b) => String(a.description).localeCompare(String(b.description)));
  const error = mapped.error ?? all.error ?? change.error;

  return (
    <section className="card" aria-label="Complaints">
      <h2>{disease.code} {disease.title}</h2>
      {error ? <p className="alert alert--error" role="alert">{error.message}</p> : null}
      {mapped.data?.length === 0 ? <p className="empty-state">No complaints mapped yet.</p> : null}
      {mapped.data?.length ? (
        <div className="table-wrap"><table className="data-table">
          <thead>
            <tr><th>Complaint</th><th>Mapped on</th><th>Review</th>{canEdit ? <th>Actions</th> : null}</tr>
          </thead>
          <tbody>
            {mapped.data.map((m) => (
              <tr key={m.complaintId}>
                <td>{m.description}</td>
                <td><code>{m.diseaseCode}</code></td>
                <td>{m.reviewed ? "Confirmed" : "Starter, needs clinical review"}</td>
                {canEdit ? (
                  <td>
                    {m.reviewed ? null : (
                      <button className="btn btn-secondary btn-sm" disabled={change.isPending} aria-label={`Confirm ${m.description}`}
                        onClick={() => change.mutate({ id: m.complaintId, method: "PUT", code: m.diseaseCode })}>
                        Confirm
                      </button>
                    )}{" "}
                    <button className="btn btn-secondary btn-sm" disabled={change.isPending} aria-label={`Remove ${m.description}`}
                      onClick={() => {
                        if (m.diseaseCode === disease.code || window.confirm(`This removes it from ${m.diseaseCode} and every code under it. Continue?`)) {
                          change.mutate({ id: m.complaintId, method: "DELETE", code: m.diseaseCode });
                        }
                      }}>
                      Remove
                    </button>
                  </td>
                ) : null}
              </tr>
            ))}
          </tbody>
        </table></div>
      ) : null}
      {canEdit ? (
        <div className="toolbar-row">
          <div className="field">
            <label htmlFor="add-complaint">Add complaint</label>
            <select id="add-complaint" value={adding} onChange={(e) => setAdding(e.target.value)}>
              <option value="">Select a complaint</option>
              {available.map((c) => <option key={String(c.id)} value={String(c.id)}>{String(c.description)}</option>)}
            </select>
          </div>
          <button className="btn btn-primary" disabled={!adding || change.isPending}
            onClick={() => change.mutate({ id: Number(adding), method: "PUT", code: disease.code })}>
            Add
          </button>
        </div>
      ) : null}
    </section>
  );
}
