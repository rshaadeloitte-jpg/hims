import { useEffect, useState } from "react";
import { Box, Button, Flex, HStack, Text, VStack, SimpleGrid, Input, Badge } from "@chakra-ui/react";
import { useNavigate } from "react-router-dom";
import { PageHeader, LoadingState, ErrorState } from "../../components/ui";
import { FormField, TextInput } from "../../components/ui/form";
import { mastersApi } from "../../api/client";
import { useCurrentHospital, useUpdateCurrentHospital, useUpdateOnboarding } from "./queries";
import { getSessionClaims } from "../auth/session";

type DeptRow = { code: string; description: string; clinical: boolean };
type DoctorRow = { firstName: string; lastName: string };
type StaffRow = { fullName: string; username: string; password: string; role: string };

const STANDARD_DEPTS: DeptRow[] = [
  { code: "GENMED", description: "General Medicine", clinical: true },
  { code: "GENSURG", description: "General Surgery", clinical: true },
  { code: "PAEDS", description: "Paediatrics", clinical: true },
  { code: "OBGYN", description: "Obstetrics & Gynaecology", clinical: true },
  { code: "ORTHO", description: "Orthopaedics", clinical: true },
  { code: "EMERG", description: "Emergency", clinical: true },
  { code: "RADIO", description: "Radiology", clinical: false },
  { code: "LAB", description: "Laboratory", clinical: false },
  { code: "PHARM", description: "Pharmacy", clinical: false },
];

export function OnboardingWizard() {
  const navigate = useNavigate();
  const hospitalQ = useCurrentHospital();
  const updateHospital = useUpdateCurrentHospital();
  const onboardingMut = useUpdateOnboarding();
  const [step, setStep] = useState(0);
  const hospitalId = getSessionClaims()?.unitId;

  // Step 1 local state
  const [profile, setProfile] = useState<Record<string, string>>({});
  useEffect(() => {
    if (hospitalQ.data) {
      setProfile({
        name: hospitalQ.data.name ?? "",
        hospitalType: (hospitalQ.data.hospitalType as string) ?? "",
        bedCapacity: hospitalQ.data.bedCapacity != null ? String(hospitalQ.data.bedCapacity) : "",
        registrationNo: (hospitalQ.data.registrationNo as string) ?? "",
        addressLine1: (hospitalQ.data.addressLine1 as string) ?? "",
        city: (hospitalQ.data.city as string) ?? "",
        state: (hospitalQ.data.state as string) ?? "",
        country: (hospitalQ.data.country as string) ?? "",
        pincode: (hospitalQ.data.pincode as string) ?? "",
        contactNo: (hospitalQ.data.contactNo as string) ?? "",
        email: (hospitalQ.data.email as string) ?? "",
      });
    }
  }, [hospitalQ.data]);

  const [depts, setDepts] = useState<DeptRow[]>([]);
  const [deptDone, setDeptDone] = useState(false);
  const [doctors, setDoctors] = useState<DoctorRow[]>([{ firstName: "", lastName: "" }]);
  const [staff, setStaff] = useState<StaffRow[]>([{ fullName: "", username: "", password: "", role: "staff" }]);
  const [roles, setRoles] = useState<{ roleId: number; roleName: string }[]>([]);

  useEffect(() => {
    // fetch existing departments to avoid re-post
    if (!hospitalId) return;
    mastersApi.listScoped("departmentmaster", { unitId: hospitalId, page: 0, count: 100 }).then((rows) => {
      if (rows.length > 0) setDeptDone(true);
    }).catch(() => {});
    // fetch roles
    fetch(`/api/v1/roles`, { headers: hospitalId ? {} : {} }).then((r) => r.ok ? r.json() : []).then((data: unknown) => {
      if (Array.isArray(data)) setRoles(data as never);
    }).catch(() => {});
  }, [hospitalId]);

  const saveOnboarding = async (nextStep: number, completed = false) => {
    await onboardingMut.mutateAsync({ step: nextStep, completed });
  };

  const handleStep1 = async () => {
    const payload: Record<string, unknown> = {
      name: profile.name,
      hospitalType: profile.hospitalType || undefined,
      bedCapacity: profile.bedCapacity ? Number(profile.bedCapacity) : undefined,
      registrationNo: profile.registrationNo || undefined,
      addressLine1: profile.addressLine1 || undefined,
      city: profile.city || undefined,
      state: profile.state || undefined,
      country: profile.country || undefined,
      pincode: profile.pincode || undefined,
      contactNo: profile.contactNo || undefined,
      email: profile.email || undefined,
    };
    await updateHospital.mutateAsync(payload as never);
    // ensure unit master
    if (hospitalId) {
      const unitPayload = {
        id: hospitalId,
        code: hospitalQ.data?.code ?? "",
        name: profile.name,
        addressline1: profile.addressLine1,
        city: profile.city,
        state: profile.state,
        country: profile.country,
        pincode: profile.pincode,
        contactno: profile.contactNo,
        email: profile.email,
      };
      try {
        await mastersApi.getById("unitmaster", hospitalId);
        await mastersApi.update("unitmaster", hospitalId, unitPayload as never);
      } catch {
        try {
          await mastersApi.create("unitmaster", unitPayload as never);
        } catch { /* ignore */ }
      }
    }
    await saveOnboarding(1);
    setStep(1);
  };

  const handleStep2 = async () => {
    if (hospitalId && depts.length > 0 && !deptDone) {
      for (const d of depts) {
        if (!d.code) continue;
        try {
          await mastersApi.create("departmentmaster", { code: d.code, description: d.description, clinical: d.clinical } as never, hospitalId);
        } catch { /* ignore */ }
      }
      setDeptDone(true);
    }
    await saveOnboarding(2);
    setStep(2);
  };

  const handleStep3 = async () => {
    if (hospitalId) {
      for (const doc of doctors) {
        if (!doc.firstName) continue;
        try {
          await mastersApi.create("doctor", { firstName: doc.firstName, lastName: doc.lastName } as never, hospitalId);
        } catch { /* ignore */ }
      }
    }
    await saveOnboarding(3);
    setStep(3);
  };

  const handleStep4 = async () => {
    for (const s of staff) {
      if (!s.username || !s.password) continue;
      const role = roles.find((r) => r.roleName.toLowerCase() === s.role.toLowerCase());
      const roleIds = role ? [role.roleId] : [];
      try {
        await fetch(`/api/v1/users`, {
          method: "POST",
          headers: { "Content-Type": "application/json", Authorization: `Bearer ${localStorage.getItem("access_token")}` },
          body: JSON.stringify({ username: s.username, password: s.password, fullName: s.fullName, unitId: hospitalId, roleIds }),
        });
      } catch { /* ignore */ }
    }
    await saveOnboarding(4);
    setStep(4);
  };

  const handleFinish = async () => {
    await saveOnboarding(5, true);
    navigate("/", { replace: true });
  };

  if (hospitalQ.isLoading) return <LoadingState />;
  if (hospitalQ.isError) return <ErrorState description={String(hospitalQ.error)} />;

  const steps = ["Hospital profile", "Departments", "Doctors", "Staff users", "Finish"];

  return (
    <Box>
      <PageHeader title="Hospital Onboarding" description={`Step ${step + 1} of ${steps.length}: ${steps[step]}`} />
      <HStack gap={2} mb={6} wrap="wrap">
        {steps.map((label, idx) => (
          <Badge key={label} colorPalette={idx === step ? "green" : idx < step ? "gray" : "gray"} variant={idx === step ? "solid" : "subtle"} px={3} py={1} borderRadius="full">
            {idx + 1}. {label}
          </Badge>
        ))}
      </HStack>

      {step === 0 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
            <FormField label="Hospital name" required>
              <TextInput value={profile.name ?? ""} onChange={(e) => setProfile((p) => ({ ...p, name: e.target.value }))} />
            </FormField>
            <FormField label="Contact number">
              <TextInput value={profile.contactNo ?? ""} onChange={(e) => setProfile((p) => ({ ...p, contactNo: e.target.value }))} />
            </FormField>
            <FormField label="Email">
              <TextInput value={profile.email ?? ""} onChange={(e) => setProfile((p) => ({ ...p, email: e.target.value }))} />
            </FormField>
            <FormField label="City">
              <TextInput value={profile.city ?? ""} onChange={(e) => setProfile((p) => ({ ...p, city: e.target.value }))} />
            </FormField>
            <FormField label="State">
              <TextInput value={profile.state ?? ""} onChange={(e) => setProfile((p) => ({ ...p, state: e.target.value }))} />
            </FormField>
            <FormField label="Bed capacity">
              <TextInput type="number" value={profile.bedCapacity ?? ""} onChange={(e) => setProfile((p) => ({ ...p, bedCapacity: e.target.value }))} />
            </FormField>
          </SimpleGrid>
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
          {depts.map((d, idx) => (
            <HStack key={idx} gap={2}>
              <Input placeholder="Code" value={d.code} onChange={(e) => setDepts((prev) => prev.map((x, i) => i === idx ? { ...x, code: e.target.value } : x))} />
              <Input placeholder="Description" value={d.description} onChange={(e) => setDepts((prev) => prev.map((x, i) => i === idx ? { ...x, description: e.target.value } : x))} />
              <label><input type="checkbox" checked={d.clinical} onChange={(e) => setDepts((prev) => prev.map((x, i) => i === idx ? { ...x, clinical: e.target.checked } : x))} /> Clinical</label>
              <Button size="xs" onClick={() => setDepts((prev) => prev.filter((_, i) => i !== idx))}>Remove</Button>
            </HStack>
          ))}
          <Button size="sm" variant="outline" onClick={() => setDepts((prev) => [...prev, { code: "", description: "", clinical: false }])}>Add row</Button>
          <HStack>
            <Button variant="primary" onClick={handleStep2} loading={onboardingMut.isPending}>Save &amp; continue</Button>
            <Button variant="ghost" onClick={async () => { await saveOnboarding(2); setStep(2); }}>Skip</Button>
          </HStack>
        </VStack>
      )}

      {step === 2 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <Text fontWeight="semibold">Doctors (optional)</Text>
          {doctors.map((doc, idx) => (
            <HStack key={idx} gap={2}>
              <Input placeholder="First name" value={doc.firstName} onChange={(e) => setDoctors((prev) => prev.map((x, i) => i === idx ? { ...x, firstName: e.target.value } : x))} />
              <Input placeholder="Last name" value={doc.lastName} onChange={(e) => setDoctors((prev) => prev.map((x, i) => i === idx ? { ...x, lastName: e.target.value } : x))} />
              <Button size="xs" onClick={() => setDoctors((prev) => prev.filter((_, i) => i !== idx))}>Remove</Button>
            </HStack>
          ))}
          <Button size="sm" variant="outline" onClick={() => setDoctors((prev) => [...prev, { firstName: "", lastName: "" }])}>Add row</Button>
          <HStack>
            <Button variant="primary" onClick={handleStep3} loading={onboardingMut.isPending}>Save &amp; continue</Button>
            <Button variant="ghost" onClick={async () => { await saveOnboarding(3); setStep(3); }}>Skip</Button>
          </HStack>
        </VStack>
      )}

      {step === 3 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <Text fontWeight="semibold">Staff users (optional)</Text>
          {staff.map((s, idx) => (
            <HStack key={idx} gap={2} wrap="wrap">
              <Input placeholder="Full name" value={s.fullName} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, fullName: e.target.value } : x))} maxW="160px" />
              <Input placeholder="Username" value={s.username} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, username: e.target.value } : x))} maxW="140px" />
              <Input placeholder="Password" type="password" value={s.password} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, password: e.target.value } : x))} maxW="140px" />
              <select value={s.role} onChange={(e) => setStaff((prev) => prev.map((x, i) => i === idx ? { ...x, role: e.target.value } : x))} style={{ padding: 8, borderRadius: 6, border: "1px solid #E5E7EB" }}>
                <option value="admin">admin</option>
                <option value="staff">staff</option>
              </select>
              <Button size="xs" onClick={() => setStaff((prev) => prev.filter((_, i) => i !== idx))}>Remove</Button>
            </HStack>
          ))}
          <Button size="sm" variant="outline" onClick={() => setStaff((prev) => [...prev, { fullName: "", username: "", password: "", role: "staff" }])}>Add row</Button>
          <HStack>
            <Button variant="primary" onClick={handleStep4} loading={onboardingMut.isPending}>Save &amp; continue</Button>
            <Button variant="ghost" onClick={async () => { await saveOnboarding(4); setStep(4); }}>Skip</Button>
          </HStack>
        </VStack>
      )}

      {step === 4 && (
        <VStack gap={4} align="stretch" bg="white" p={6} borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <Text>Review completed. Click complete to finish onboarding.</Text>
          <Flex gap={3}>
            <Button variant="primary" onClick={handleFinish} loading={onboardingMut.isPending}>Complete onboarding</Button>
            <Button variant="ghost" onClick={() => setStep(0)}>Back to start</Button>
          </Flex>
        </VStack>
      )}
    </Box>
  );
}
