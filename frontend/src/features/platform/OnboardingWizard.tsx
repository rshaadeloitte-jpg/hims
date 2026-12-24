import { useEffect, useState } from "react";
import { Box, Button, Flex, HStack, Text, VStack, SimpleGrid, Input, Badge, Checkbox } from "@chakra-ui/react";
import { useNavigate } from "react-router-dom";
import { PageHeader, LoadingState, ErrorState, EmptyStateView } from "../../components/ui";
import { HimsSelect } from "../../components/ui";
import { FormField, TextInput } from "../../components/ui/form";
import { mastersApi, ApiError } from "../../api/client";
import { useCurrentHospital, useUpdateCurrentHospital, useUpdateOnboarding, api as platformApi } from "./queries";
import { getSessionClaims } from "../auth/session";
import { COUNTRIES, fieldRules } from "./countryRules";
import { hospitalProfileSchema } from "./zodSchema";

type DeptRow = { code: string; description: string; isclinical: boolean };
type DoctorRow = { firstName: string; lastName: string };
type StaffRow = { fullName: string; username: string; password: string; role: string };

const STANDARD_DEPTS: DeptRow[] = [
  { code: "GENMED", description: "General Medicine", isclinical: true },
  { code: "GENSURG", description: "General Surgery", isclinical: true },
  { code: "PAEDS", description: "Paediatrics", isclinical: true },
  { code: "OBGYN", description: "Obstetrics & Gynaecology", isclinical: true },
  { code: "ORTHO", description: "Orthopaedics", isclinical: true },
  { code: "EMERG", description: "Emergency", isclinical: true },
  { code: "RADIO", description: "Radiology", isclinical: false },
  { code: "LAB", description: "Laboratory", isclinical: false },
  { code: "PHARM", description: "Pharmacy", isclinical: false },
];

const HOSPITAL_TYPES = ["MULTI_SPECIALITY","SUPER_SPECIALITY","CLINIC","NURSING_HOME","DIAGNOSTIC_CENTRE","OTHER"] as const;

type ResultLine = { ok: boolean; text: string };

function apiErrorMessage(err: unknown): string {
  if (err instanceof ApiError) return `${err.code ? err.code + ": " : ""}${err.message}`;
  if (err instanceof Error) {
    const code = (err as Error & { code?: string }).code;
    return code ? `${code}: ${err.message}` : err.message;
  }
  return String(err);
}

export function OnboardingWizard() {
  const navigate = useNavigate();
  const hospitalQ = useCurrentHospital();
  const updateHospital = useUpdateCurrentHospital();
  const onboardingMut = useUpdateOnboarding();
  const claims = getSessionClaims();
  const hospitalId = claims?.unitId;

  const [step, setStep] = useState(0);
  // clamp onboardingStep to 0..4
  useEffect(() => {
    if (hospitalQ.data?.onboardingStep != null) {
      const s = Math.max(0, Math.min(4, Number(hospitalQ.data.onboardingStep)));
      setStep(s);
    }
  }, [hospitalQ.data?.onboardingStep]);

  // Step 1 local state
  const [profile, setProfile] = useState<Record<string, string>>({});
  const [profileErrors, setProfileErrors] = useState<Partial<Record<string, string[]>>>({});
  const rules = fieldRules(profile.country);
  useEffect(() => {
    if (hospitalQ.data) {
      // Country used to be free text: keep it only when it names a listed country.
      const country = hospitalQ.data.country?.trim().toLowerCase();
      setProfile({
        name: hospitalQ.data.name ?? "",
        hospitalType: (hospitalQ.data.hospitalType as string) ?? "",
        bedCapacity: hospitalQ.data.bedCapacity != null ? String(hospitalQ.data.bedCapacity) : "",
        registrationNo: (hospitalQ.data.registrationNo as string) ?? "",
        addressLine1: (hospitalQ.data.addressLine1 as string) ?? "",
        city: (hospitalQ.data.city as string) ?? "",
        state: (hospitalQ.data.state as string) ?? "",
        country: COUNTRIES.find((c) => c.toLowerCase() === country) ?? "",
        pincode: (hospitalQ.data.pincode as string) ?? "",
        contactNo: (hospitalQ.data.contactNo as string) ?? "",
        email: (hospitalQ.data.email as string) ?? "",
      });
    }
  }, [hospitalQ.data]);

  const [depts, setDepts] = useState<DeptRow[]>([]);
  const [existingDepts, setExistingDepts] = useState<{ code: string; description: string }[]>([]);
  const [deptSavedCodes, setDeptSavedCodes] = useState<Set<string>>(new Set());
  const [deptResults, setDeptResults] = useState<ResultLine[]>([]);

  const [doctors, setDoctors] = useState<DoctorRow[]>([{ firstName: "", lastName: "" }]);
  const [doctorResults, setDoctorResults] = useState<ResultLine[]>([]);
  const [doctorFieldErrors, setDoctorFieldErrors] = useState<Record<number, string>>({});
  const [doctorSaved, setDoctorSaved] = useState<Set<string>>(new Set()); // key = firstName|lastName

  const [staff, setStaff] = useState<StaffRow[]>([{ fullName: "", username: "", password: "", role: "staff" }]);
  const [staffResults, setStaffResults] = useState<ResultLine[]>([]);
  const [staffFieldErrors, setStaffFieldErrors] = useState<Record<number, string>>({});
  const [staffSaved, setStaffSaved] = useState<Set<string>>(new Set());
  const [roles, setRoles] = useState<{ id: number; code: string }[]>([]);
  const [rolesError, setRolesError] = useState<string | null>(null);

  const [step1Results, setStep1Results] = useState<ResultLine[]>([]);

  // summary for finish
  const [summary, setSummary] = useState<{ depts: number; doctors: number; users: number } | null>(null);

  useEffect(() => {
    if (!hospitalId) return;
    mastersApi.listScoped("departmentmaster", { unitId: hospitalId, page: 0, count: 100 })
      .then((rows) => {
        const mapped = rows.map((r) => ({ code: String((r as Record<string, unknown>).code ?? ""), description: String((r as Record<string, unknown>).description ?? "") }));
        setExistingDepts(mapped);
      })
      .catch(() => {});
    // fetch roles via shared api helper (authenticated)
    platformApi<{ id:number;code:string }[]>("/api/v1/roles")
      .then((data) => {
        if (Array.isArray(data)) setRoles(data.map((r: unknown) => {
          const o = r as Record<string, unknown>;
          return { id: Number(o.id), code: String(o.code ?? "") };
        }));
      })
      .catch((e: unknown) => {
        setRolesError(apiErrorMessage(e));
      });
  }, [hospitalId]);

  // fetch summary when entering finish step
  useEffect(() => {
    if (step !== 4 || !hospitalId) return;
    Promise.all([
      mastersApi.listScoped("departmentmaster", { unitId: hospitalId, page: 0, count: 100 }).then((r) => r.length).catch(() => 0),
      mastersApi.listScoped("doctor", { unitId: hospitalId, page: 0, count: 100 }).then((r) => r.length).catch(() => 0),
      platformApi<unknown[]>("/api/v1/users").then((arr) => Array.isArray(arr) ? arr.length : 0).catch(() => {
        // fallback with unitId param
        return platformApi<unknown[]>(`/api/v1/users?unitId=${hospitalId}`).then((a) => Array.isArray(a) ? a.length : 0).catch(() => 0);
      }),
    ]).then(([d, doc, u]) => setSummary({ depts: d, doctors: doc, users: u }));
  }, [step, hospitalId]);

  const saveOnboarding = async (nextStep: number, completed = false) => {
    await onboardingMut.mutateAsync({ step: nextStep, completed });
  };

  const handleStep1 = async () => {
    setStep1Results([]);
    const parsed = hospitalProfileSchema.safeParse(profile);
    setProfileErrors(parsed.success ? {} : parsed.error.flatten().fieldErrors);
    if (!parsed.success) return;
    const valid = parsed.data;
    const payload: Record<string, unknown> = {
      name: valid.name,
      hospitalType: valid.hospitalType || undefined,
      bedCapacity: valid.bedCapacity,
      registrationNo: valid.registrationNo || undefined,
      addressLine1: valid.addressLine1 || undefined,
      city: valid.city || undefined,
      state: valid.state || undefined,
      country: valid.country || undefined,
      pincode: valid.pincode || undefined,
      contactNo: valid.contactNo || undefined,
      email: valid.email || undefined,
    };
    try {
      await updateHospital.mutateAsync(payload as never);
    } catch (e: unknown) {
      setStep1Results([{ ok: false, text: apiErrorMessage(e) }]);
      return;
    }
    if (hospitalId) {
      const unitPayload = {
        id: hospitalId,
        code: hospitalQ.data?.code ?? "",
        name: valid.name,
        addressline1: valid.addressLine1,
        city: valid.city,
        state: valid.state,
        country: valid.country || hospitalQ.data?.country,
        pincode: valid.pincode,
        contactno: valid.contactNo,
        email: valid.email,
      };
      try {
        await mastersApi.getById("unitmaster", hospitalId);
        await mastersApi.update("unitmaster", hospitalId, unitPayload as never);
      } catch {
        try {
          await mastersApi.create("unitmaster", unitPayload as never);
        } catch (e: unknown) {
          setStep1Results([{ ok: false, text: apiErrorMessage(e) }]);
          return;
        }
      }
    }
    setStep1Results([{ ok: true, text: "Hospital profile saved" }]);
    try {
      await saveOnboarding(1);
    } catch (e: unknown) {
      setStep1Results((prev) => [...prev, { ok: false, text: apiErrorMessage(e) }]);
      return;
    }
    setStep(1);
  };

  const handleStep2 = async () => {
    setDeptResults([]);
    if (!hospitalId) return;
    const existingCodes = new Set(existingDepts.map((d) => d.code.toUpperCase()));
    for (const c of deptSavedCodes) existingCodes.add(c.toUpperCase());

    const toSave = depts.filter((d) => d.code.trim() !== "");
    const newRows = toSave.filter((d) => !existingCodes.has(d.code.trim().toUpperCase()));

    const results: ResultLine[] = [];
    // show skipped as info? not required, but we can list existing as read-only below, not as result
    let hadFailure = false;
    const newlySaved = new Set(deptSavedCodes);
    for (const d of newRows) {
      const code = d.code.trim();
      try {
        await mastersApi.create("departmentmaster", { code, description: d.description, isclinical: d.isclinical, status: true } as never, hospitalId);
        results.push({ ok: true, text: `Saved ${code}` });
        newlySaved.add(code);
      } catch (e: unknown) {
        results.push({ ok: false, text: `${code}: ${apiErrorMessage(e)}` });
        hadFailure = true;
      }
    }
    setDeptResults(results);
    if (hadFailure) {
      setDeptSavedCodes(newlySaved);
      // update existingDepts to include newly saved? not needed but keep saved set
      return;
    }
    // success: update saved set and existing list for display
    setDeptSavedCodes(newlySaved);
    if (newRows.length > 0) {
      // refresh existing list optimistically
      setExistingDepts((prev) => [...prev, ...newRows.map((d) => ({ code: d.code.trim(), description: d.description }))]);
    }
    // if there were failures due to skipped? no
    // even if no new rows (all skipped) we still advance
    try {
      await saveOnboarding(2);
    } catch (e: unknown) {
      setDeptResults((prev) => [...prev, { ok: false, text: apiErrorMessage(e) }]);
      return;
    }
    setStep(2);
  };

  const handleStep3 = async () => {
    setDoctorResults([]);
    setDoctorFieldErrors({});
    if (!hospitalId) return;
    const fieldErrors: Record<number, string> = {};
    const toSave: { idx: number; doc: DoctorRow }[] = [];
    doctors.forEach((doc, idx) => {
      const fn = doc.firstName.trim();
      const ln = doc.lastName.trim();
      // skip completely empty rows
      if (!fn && !ln) return;
      if (!fn || !ln) {
        fieldErrors[idx] = "Both first and last name are required";
        return;
      }
      const key = `${fn}|${ln}`;
      if (doctorSaved.has(key)) return; // already saved
      toSave.push({ idx, doc: { firstName: fn, lastName: ln } });
    });
    if (Object.keys(fieldErrors).length > 0) {
      setDoctorFieldErrors(fieldErrors);
      const results: ResultLine[] = Object.entries(fieldErrors).map(([k, msg]) => ({ ok: false, text: `Row ${Number(k)+1}: ${msg}` }));
      setDoctorResults(results);
      return;
    }
    if (toSave.length === 0) {
      // nothing to save, just advance
      try {
        await saveOnboarding(3);
      } catch (e: unknown) {
        setDoctorResults([{ ok: false, text: apiErrorMessage(e) }]);
        return;
      }
      setStep(3);
      return;
    }
    const results: ResultLine[] = [];
    let hadFailure = false;
    const newSaved = new Set(doctorSaved);
    for (const { doc } of toSave) {
      const key = `${doc.firstName}|${doc.lastName}`;
      try {
        await mastersApi.create("doctor", { firstName: doc.firstName, lastName: doc.lastName, status: true } as never, hospitalId);
        results.push({ ok: true, text: `Saved ${doc.firstName} ${doc.lastName}` });
        newSaved.add(key);
      } catch (e: unknown) {
        results.push({ ok: false, text: `${doc.firstName} ${doc.lastName}: ${apiErrorMessage(e)}` });
        hadFailure = true;
      }
    }
    setDoctorResults(results);
    setDoctorSaved(newSaved);
    if (hadFailure) return;
    try {
      await saveOnboarding(3);
    } catch (e: unknown) {
      setDoctorResults((prev) => [...prev, { ok: false, text: apiErrorMessage(e) }]);
      return;
    }
    setStep(3);
  };

  const handleStep4 = async () => {
    setStaffResults([]);
    setStaffFieldErrors({});
    if (!hospitalId) return;
    // validate roles fetch error?
    const fieldErrors: Record<number, string> = {};
    const toSave: { idx: number; s: StaffRow }[] = [];
    staff.forEach((s, idx) => {
      const u = s.username.trim();
      const p = s.password;
      if (!u && !p && !s.fullName.trim()) return; // empty row skip
      if (u.length < 3) {
        fieldErrors[idx] = "Username must be at least 3 characters";
        return;
      }
      if (p.length < 8) {
        fieldErrors[idx] = "Password must be at least 8 characters";
        return;
      }
      const key = u;
      if (staffSaved.has(key)) return;
      toSave.push({ idx, s });
    });
    if (Object.keys(fieldErrors).length > 0) {
      setStaffFieldErrors(fieldErrors);
      const results: ResultLine[] = Object.entries(fieldErrors).map(([k, msg]) => ({ ok: false, text: `Row ${Number(k)+1}: ${msg}` }));
      setStaffResults(results);
      return;
    }
    if (rolesError) {
      setStaffResults([{ ok: false, text: rolesError }]);
      return;
    }
    if (toSave.length === 0) {
      try {
        await saveOnboarding(4);
      } catch (e: unknown) {
        setStaffResults([{ ok: false, text: apiErrorMessage(e) }]);
        return;
      }
      setStep(4);
      return;
    }
    const results: ResultLine[] = [];
    let hadFailure = false;
    const newSaved = new Set(staffSaved);
    for (const { s } of toSave) {
      const role = roles.find((r) => r.code.toLowerCase() === s.role.toLowerCase());
      const roleIds = role ? [role.id] : [];
      try {
        const res = await fetch(`/api/v1/users`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ username: s.username.trim(), password: s.password, fullName: s.fullName, unitId: hospitalId, roleIds }),
        });
        if (!res.ok) {
          let text = await res.text();
          let msg = text;
          try {
            const j = JSON.parse(text);
            if (j.message) msg = j.message;
            else if (j.errorCode) msg = `${j.errorCode}: ${msg}`;
          } catch {}
          throw new Error(msg);
        }
        results.push({ ok: true, text: `Saved ${s.username}` });
        newSaved.add(s.username.trim());
      } catch (e: unknown) {
        results.push({ ok: false, text: `${s.username}: ${apiErrorMessage(e)}` });
        hadFailure = true;
      }
    }
    setStaffResults(results);
    setStaffSaved(newSaved);
    if (hadFailure) return;
    try {
      await saveOnboarding(4);
    } catch (e: unknown) {
      setStaffResults((prev) => [...prev, { ok: false, text: apiErrorMessage(e) }]);
      return;
    }
    setStep(4);
  };

  const handleFinish = async () => {
    await saveOnboarding(5, true);
    navigate("/", { replace: true });
  };

  if (!hospitalId) {
    return <EmptyStateView title="No hospital context" description="Onboarding needs a hospital context. Please log in with a hospital account or ask your administrator to assign you to a hospital." />;
  }

  if (hospitalQ.isLoading) return <LoadingState />;
  if (hospitalQ.isError) return <ErrorState description={String(hospitalQ.error)} />;

  const steps = ["Hospital profile", "Departments", "Doctors", "Staff users", "Finish"];

  return (
    <Box>
      <PageHeader title="Hospital Onboarding" description={`Step ${step + 1} of ${steps.length}: ${steps[step]}`} />
      <HStack gap={2} mb={6} wrap="wrap">
        {steps.map((label, idx) => (
          <Badge
            key={label}
            colorPalette={idx === step ? "green" : idx < step ? "gray" : "gray"}
            variant={idx === step ? "solid" : "subtle"}
            px={3} py={1}
            borderRadius="full"
            cursor="pointer"
            onClick={() => setStep(idx)}
          >
            {idx + 1}. {label}
          </Badge>
        ))}
      </HStack>

      {step === 0 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
            <FormField label="Hospital name" required error={profileErrors.name?.[0]}>
              <TextInput maxLength={255} value={profile.name ?? ""} onChange={(e) => setProfile((p) => ({ ...p, name: e.target.value }))} />
            </FormField>
            <FormField label="Hospital type">
              <HimsSelect value={profile.hospitalType ?? ""} onChange={(e) => setProfile((p) => ({ ...p, hospitalType: e.target.value }))}>
                <option value="">Select type</option>
                {HOSPITAL_TYPES.map((t) => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </HimsSelect>
            </FormField>
            <FormField label="Country" error={profileErrors.country?.[0]}>
              <HimsSelect value={profile.country ?? ""} onChange={(e) => setProfile((p) => ({ ...p, country: e.target.value }))}>
                <option value="">Select country</option>
                {COUNTRIES.map((c) => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </HimsSelect>
            </FormField>
            <FormField label="Registration number" error={profileErrors.registrationNo?.[0]} helper={rules.registrationNo.hint}>
              <TextInput maxLength={rules.registrationNo.maxLength} value={profile.registrationNo ?? ""} onChange={(e) => setProfile((p) => ({ ...p, registrationNo: e.target.value }))} />
            </FormField>
            <FormField label="Address" error={profileErrors.addressLine1?.[0]}>
              <TextInput maxLength={255} value={profile.addressLine1 ?? ""} onChange={(e) => setProfile((p) => ({ ...p, addressLine1: e.target.value }))} />
            </FormField>
            <FormField label="Pincode" error={profileErrors.pincode?.[0]} helper={rules.pincode.hint}>
              <TextInput maxLength={rules.pincode.maxLength} value={profile.pincode ?? ""} onChange={(e) => setProfile((p) => ({ ...p, pincode: e.target.value }))} />
            </FormField>
            <FormField label="Contact number" error={profileErrors.contactNo?.[0]} helper={rules.contactNo.hint}>
              <TextInput type="tel" maxLength={rules.contactNo.maxLength} value={profile.contactNo ?? ""} onChange={(e) => setProfile((p) => ({ ...p, contactNo: e.target.value }))} />
            </FormField>
            <FormField label="Email" error={profileErrors.email?.[0]}>
              <TextInput maxLength={255} value={profile.email ?? ""} onChange={(e) => setProfile((p) => ({ ...p, email: e.target.value }))} />
            </FormField>
            <FormField label="City" error={profileErrors.city?.[0]}>
              <TextInput maxLength={100} value={profile.city ?? ""} onChange={(e) => setProfile((p) => ({ ...p, city: e.target.value }))} />
            </FormField>
            <FormField label="State" error={profileErrors.state?.[0]}>
              <TextInput maxLength={100} value={profile.state ?? ""} onChange={(e) => setProfile((p) => ({ ...p, state: e.target.value }))} />
            </FormField>
            <FormField label="Bed capacity" error={profileErrors.bedCapacity?.[0]}>
              <TextInput inputMode="numeric" maxLength={5} value={profile.bedCapacity ?? ""} onChange={(e) => setProfile((p) => ({ ...p, bedCapacity: e.target.value }))} />
            </FormField>
          </SimpleGrid>
          {step1Results.map((r, i) => (
            <Text key={i} fontSize="sm" color={r.ok ? "green.600" : "red.600"}>{r.text}</Text>
          ))}
          <HStack>
            <Button variant="primary" onClick={handleStep1} loading={updateHospital.isPending || onboardingMut.isPending}>Save &amp; continue</Button>
            <Button variant="ghost" onClick={async () => { await saveOnboarding(1); setStep(1); }}>Skip</Button>
          </HStack>
        </VStack>
      )}

      {step === 1 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <HStack justify="space-between">
            <Text fontWeight="semibold">Departments</Text>
            <Button size="sm" onClick={() => setDepts(STANDARD_DEPTS)}>Use standard set</Button>
          </HStack>
          {existingDepts.length > 0 && (
            <Box borderWidth="1px" borderColor="gray.200" borderRadius="md" p={3} bg="gray.50">
              <Text fontSize="sm" fontWeight="semibold" mb={2}>Existing departments</Text>
              {existingDepts.map((d) => (
                <HStack key={d.code} gap={2} py={1}>
                  <Text fontSize="sm" fontWeight="medium">{d.code}</Text>
                  <Text fontSize="sm" color="gray.600">{d.description}</Text>
                </HStack>
              ))}
            </Box>
          )}
          {depts.map((d, idx) => (
            <HStack key={idx} gap={2}>
              <Input placeholder="Code" value={d.code} onChange={(e) => setDepts((prev) => prev.map((x, i) => i === idx ? { ...x, code: e.target.value } : x))} />
              <Input placeholder="Description" value={d.description} onChange={(e) => setDepts((prev) => prev.map((x, i) => i === idx ? { ...x, description: e.target.value } : x))} />
              <Checkbox.Root checked={d.isclinical} onCheckedChange={(e) => setDepts((prev) => prev.map((x, i) => i === idx ? { ...x, isclinical: !!e.checked } : x))}>
                <Checkbox.HiddenInput />
                <Checkbox.Control />
                <Checkbox.Label>Clinical</Checkbox.Label>
              </Checkbox.Root>
              <Button size="xs" onClick={() => setDepts((prev) => prev.filter((_, i) => i !== idx))}>Remove</Button>
            </HStack>
          ))}
          <Button size="sm" variant="outline" onClick={() => setDepts((prev) => [...prev, { code: "", description: "", isclinical: false }])}>Add row</Button>
          {deptResults.map((r, i) => (
            <Text key={i} fontSize="sm" color={r.ok ? "green.600" : "red.600"}>{r.text}</Text>
          ))}
          <HStack>
            <Button variant="ghost" onClick={() => setStep(0)}>Back</Button>
            <Button variant="primary" onClick={handleStep2} loading={onboardingMut.isPending}>Save &amp; continue</Button>
            <Button variant="ghost" onClick={async () => { await saveOnboarding(2); setStep(2); }}>Skip</Button>
          </HStack>
        </VStack>
      )}

      {step === 2 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <Text fontWeight="semibold">Doctors (optional)</Text>
          {doctors.map((doc, idx) => (
            <VStack key={idx} align="stretch">
              <HStack gap={2}>
                <Input placeholder="First name" value={doc.firstName} onChange={(e) => setDoctors((prev) => prev.map((x, i) => i === idx ? { ...x, firstName: e.target.value } : x))} />
                <Input placeholder="Last name" value={doc.lastName} onChange={(e) => setDoctors((prev) => prev.map((x, i) => i === idx ? { ...x, lastName: e.target.value } : x))} />
                <Button size="xs" onClick={() => setDoctors((prev) => prev.filter((_, i) => i !== idx))}>Remove</Button>
              </HStack>
              {doctorFieldErrors[idx] && <Text fontSize="sm" color="red.600">{doctorFieldErrors[idx]}</Text>}
            </VStack>
          ))}
          <Button size="sm" variant="outline" onClick={() => setDoctors((prev) => [...prev, { firstName: "", lastName: "" }])}>Add row</Button>
          {doctorResults.map((r, i) => (
            <Text key={i} fontSize="sm" color={r.ok ? "green.600" : "red.600"}>{r.text}</Text>
          ))}
          <HStack>
            <Button variant="ghost" onClick={() => setStep(1)}>Back</Button>
            <Button variant="primary" onClick={handleStep3} loading={onboardingMut.isPending}>Save &amp; continue</Button>
            <Button variant="ghost" onClick={async () => { await saveOnboarding(3); setStep(3); }}>Skip</Button>
          </HStack>
        </VStack>
      )}

      {step === 3 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <Text fontWeight="semibold">Staff users (optional)</Text>
          {rolesError && <Text fontSize="sm" color="red.600">{rolesError}</Text>}
          {staff.map((s, idx) => (
            <VStack key={idx} align="stretch">
              <HStack gap={2} wrap="wrap">
                <Input placeholder="Full name" value={s.fullName} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, fullName: e.target.value } : x))} maxW="160px" />
                <Input placeholder="Username" value={s.username} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, username: e.target.value } : x))} maxW="140px" />
                <Input placeholder="Password" type="password" value={s.password} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, password: e.target.value } : x))} maxW="140px" />
                <HimsSelect value={s.role} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, role: e.target.value } : x))} style={{ maxWidth: "140px" }}>
                  <option value="admin">admin</option>
                  <option value="staff">staff</option>
                </HimsSelect>
                <Button size="xs" onClick={() => setStaff((prev) => prev.filter((_, i) => i !== idx))}>Remove</Button>
              </HStack>
              {staffFieldErrors[idx] && <Text fontSize="sm" color="red.600">{staffFieldErrors[idx]}</Text>}
            </VStack>
          ))}
          <Button size="sm" variant="outline" onClick={() => setStaff((prev) => [...prev, { fullName: "", username: "", password: "", role: "staff" }])}>Add row</Button>
          {staffResults.map((r, i) => (
            <Text key={i} fontSize="sm" color={r.ok ? "green.600" : "red.600"}>{r.text}</Text>
          ))}
          <HStack>
            <Button variant="ghost" onClick={() => setStep(2)}>Back</Button>
            <Button variant="primary" onClick={handleStep4} loading={onboardingMut.isPending}>Save &amp; continue</Button>
            <Button variant="ghost" onClick={async () => { await saveOnboarding(4); setStep(4); }}>Skip</Button>
          </HStack>
        </VStack>
      )}

      {step === 4 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <Text fontWeight="semibold">Summary</Text>
          <Text>Hospital: {hospitalQ.data?.name ?? ""} ({hospitalQ.data?.code ?? ""})</Text>
          <Text>Departments configured: {summary ? summary.depts : "…"}</Text>
          <Text>Doctors configured: {summary ? summary.doctors : "…"}</Text>
          <Text>Users configured: {summary ? summary.users : "…"}</Text>
          <Flex gap={3}>
            <Button variant="ghost" onClick={() => setStep(3)}>Back</Button>
            <Button variant="primary" onClick={handleFinish} loading={onboardingMut.isPending}>Complete onboarding</Button>
          </Flex>
        </VStack>
      )}
    </Box>
  );
}
