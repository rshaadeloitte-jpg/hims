import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { authFetch } from "../../api/authFetch";

interface IntegrationInfo {
  code: string;
  name: string;
  mode: string;
  status: string;
  sampleEndpoint: string;
}

interface SandboxStatus {
  mode: string;
  sandboxEnabled: boolean;
  timestamp: string;
  hints: Record<string, string>;
  integrations: IntegrationInfo[];
}

interface SandboxAction {
  id: string;
  label: string;
  category: string;
  method: "GET" | "POST";
  url: string;
  body?: Record<string, unknown>;
}

const SANDBOX_ACTIONS: SandboxAction[] = [
  { id: "uidai-otp", label: "UIDAI Aadhaar OTP", category: "Identity", method: "POST", url: "/api/v1/sandbox/uidai/otp", body: { aadhaarNo: "234567890123" } },
  { id: "uidai-ekyc", label: "UIDAI Aadhaar eKYC", category: "Identity", method: "POST", url: "/api/v1/sandbox/uidai/ekyc", body: { aadhaarNo: "234567890123", otp: "123456" } },
  { id: "janaadhaar", label: "Rajasthan Jan Aadhaar", category: "Identity", method: "POST", url: "/api/v1/sandbox/janaadhaar/verify", body: { janAadhaarId: "JA2026RAJ001" } },
  { id: "abdm-session", label: "ABDM Session Token", category: "ABDM", method: "POST", url: "/api/v1/sandbox/abdm/session" },
  { id: "abdm-m1", label: "ABDM M1 (ABHA Link)", category: "ABDM", method: "POST", url: "/api/v1/sandbox/abdm/simulate/M1", body: { patientId: 1 } },
  { id: "abdm-m2", label: "ABDM M2 (HIP Care Context)", category: "ABDM", method: "POST", url: "/api/v1/sandbox/abdm/simulate/M2", body: { patientId: 1, encounterId: 1 } },
  { id: "abdm-m3", label: "ABDM M3 (HIU Consent)", category: "ABDM", method: "POST", url: "/api/v1/sandbox/abdm/simulate/M3", body: { patientId: 1 } },
  { id: "sms", label: "eSanchar SMS", category: "Messaging", method: "POST", url: "/api/v1/sandbox/sms/send", body: { recipient: "9829012345", template: "IHMS_APPT_CONFIRM", vars: { token: "OPD-012" } } },
  { id: "whatsapp", label: "WhatsApp Business", category: "Messaging", method: "POST", url: "/api/v1/sandbox/whatsapp/send", body: { recipient: "+919829012345", template: "IHMS_LAB_READY", vars: { report: "CBC" } } },
  { id: "nhcx-elig", label: "NHCX / Chiranjeevi Eligibility", category: "Claims", method: "POST", url: "/api/v1/sandbox/nhcx/eligibility", body: { schemeCode: "CHIRANJEEVI", beneficiaryId: "JA2026RAJ001", patientId: 1 } },
  { id: "nhcx-preauth", label: "NHCX Pre-Auth Approval", category: "Claims", method: "POST", url: "/api/v1/sandbox/nhcx/preauth", body: { schemeCode: "CHIRANJEEVI", packageCode: "PKG-SURG-001", requestedAmount: 45000 } },
  { id: "pacs-mwl", label: "PACS / DICOM Worklist", category: "Diagnostics", method: "GET", url: "/api/v1/sandbox/pacs/worklist" },
  { id: "lis-hl7", label: "LIS Analyzer HL7 (CBC)", category: "Diagnostics", method: "POST", url: "/api/v1/sandbox/lis/simulate-result", body: { patientId: "1001", panel: "CBC" } },
  { id: "eraktkosh", label: "e-Raktkosh Availability", category: "Clinical", method: "GET", url: "/api/v1/sandbox/eraktkosh/availability?district=Jaipur" },
  { id: "eaushadhi", label: "e-Aushadhi Warehouse Stock", category: "Clinical", method: "GET", url: "/api/v1/sandbox/eaushadhi/stock" },
  { id: "upi-pay", label: "UPI / RajPay Payment", category: "Payments", method: "POST", url: "/api/v1/sandbox/payments/initiate", body: { amount: 500, billNo: "BILL-DEMO-001", mode: "UPI" } },
  { id: "sso-providers", label: "Keycloak / RajSSO Providers", category: "Auth", method: "GET", url: "/api/v1/auth/sso/providers" },
  { id: "dispatch-all", label: "Flush Pending ABDM/SMS/WA Queues", category: "Queue", method: "POST", url: "/api/v1/sandbox/dispatch-pending" },
];

export function SandboxIntegrationsPage() {
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [running, setRunning] = useState(false);
  const [responseText, setResponseText] = useState<string>("");
  const [errorText, setErrorText] = useState<string | null>(null);

  const statusQuery = useQuery<SandboxStatus>({
    queryKey: ["sandbox-status"],
    queryFn: async () => {
      const r = await authFetch("/api/v1/sandbox/status");
      if (!r.ok) throw new Error(`HTTP ${r.status}`);
      return r.json();
    },
  });

  const logsQuery = useQuery<Array<Record<string, unknown>>>({
    queryKey: ["sandbox-logs"],
    queryFn: async () => {
      const r = await authFetch("/api/v1/sandbox/notifications/log");
      if (!r.ok) throw new Error(`HTTP ${r.status}`);
      return r.json();
    },
  });

  async function runAction(action: SandboxAction) {
    setSelectedId(action.id);
    setRunning(true);
    setErrorText(null);
    try {
      const r = await authFetch(action.url, {
        method: action.method,
        headers: action.body ? { "Content-Type": "application/json" } : undefined,
        body: action.body ? JSON.stringify(action.body) : undefined,
      });
      const text = await r.text();
      let formatted = text;
      try {
        formatted = JSON.stringify(JSON.parse(text), null, 2);
      } catch {
        // leave plain text
      }
      if (!r.ok) {
        setErrorText(`HTTP ${r.status}: ${formatted}`);
      } else {
        setResponseText(formatted);
      }
      logsQuery.refetch();
    } catch (err) {
      setErrorText(err instanceof Error ? err.message : "Request failed");
    } finally {
      setRunning(false);
    }
  }

  return (
    <section className="page">
      <header className="page__header">
        <div>
          <h1>External Integrations (Sandbox / Dummy Mode)</h1>
          <p className="text-sm text-gray-600">
            Simulated gateways for UIDAI Aadhaar, Jan Aadhaar, ABDM M0–M3, eSanchar SMS, WhatsApp, NHCX/Chiranjeevi, PACS/DICOM, e-Raktkosh, e-Aushadhi, UPI, LIS HL7, and Keycloak/RajSSO.
          </p>
        </div>
        {statusQuery.data && (
          <span className="badge badge--success">
            Mode: {statusQuery.data.mode} ({statusQuery.data.integrations.length} active)
          </span>
        )}
      </header>

      {statusQuery.data?.hints && (
        <div className="card" style={{ marginBottom: "1rem", padding: "0.75rem 1rem" }}>
          <strong>Sandbox Test Hints:</strong>{" "}
          {Object.entries(statusQuery.data.hints).map(([k, v]) => (
            <span key={k} style={{ marginRight: "1rem", fontSize: "0.85rem" }}>
              <code>{k}</code>: <strong>{v}</strong>
            </span>
          ))}
        </div>
      )}

      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "1rem", alignItems: "start" }}>
        <div className="card" style={{ padding: "1rem" }}>
          <h2 style={{ marginTop: 0, fontSize: "1.05rem" }}>Simulate External Call</h2>
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "0.5rem" }}>
            {SANDBOX_ACTIONS.map((a) => (
              <button
                key={a.id}
                type="button"
                className={selectedId === a.id ? "btn btn--primary" : "btn btn--secondary"}
                disabled={running}
                onClick={() => runAction(a)}
                style={{ textAlign: "left", padding: "0.5rem 0.75rem" }}
              >
                <div style={{ fontSize: "0.7rem", opacity: 0.75 }}>{a.category} · {a.method}</div>
                <div style={{ fontWeight: 600, fontSize: "0.85rem" }}>{a.label}</div>
              </button>
            ))}
          </div>
        </div>

        <div className="card" style={{ padding: "1rem" }}>
          <h2 style={{ marginTop: 0, fontSize: "1.05rem" }}>Simulated Gateway Response</h2>
          {errorText && (
            <pre style={{ background: "#fef2f2", color: "#991b1b", padding: "0.75rem", borderRadius: 6, overflow: "auto", maxHeight: 360 }}>
              {errorText}
            </pre>
          )}
          <pre style={{ background: "#0f172a", color: "#e2e8f0", padding: "0.75rem", borderRadius: 6, overflow: "auto", minHeight: 220, maxHeight: 420, fontSize: "0.8rem" }}>
            {running ? "Calling sandbox gateway..." : responseText || "Click any integration button on the left to test its dummy response."}
          </pre>
        </div>
      </div>

      <div className="card" style={{ marginTop: "1rem", padding: "1rem" }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "0.5rem" }}>
          <h2 style={{ margin: 0, fontSize: "1.05rem" }}>Recent Sandbox Activity Log</h2>
          <button type="button" className="btn btn--secondary" onClick={() => logsQuery.refetch()}>
            Refresh
          </button>
        </div>
        {!logsQuery.data || logsQuery.data.length === 0 ? (
          <p className="text-sm text-gray-500">No sandbox calls recorded yet in this session.</p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Integration</th>
                <th>Target</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {logsQuery.data.slice(0, 20).map((entry, idx) => (
                <tr key={String(entry.id ?? idx)}>
                  <td>{String(entry.timestamp ?? "")}</td>
                  <td><code>{String(entry.integration ?? "")}</code></td>
                  <td>{String(entry.target ?? "")}</td>
                  <td><span className="badge badge--success">{String(entry.status ?? "")}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}
