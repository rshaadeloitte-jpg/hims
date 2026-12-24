import { useState } from "react";
import { Box, Button, Heading, HStack, SimpleGrid, Text, Input, VStack, Badge } from "@chakra-ui/react";
import { useNavigate } from "react-router-dom";
import { PageHeader, StatusBadge, LoadingState, ErrorState } from "../../components/ui";
import { HimsSelect } from "../../components/ui";
import { FormField, TextInput } from "../../components/ui/form";
import { usePlatformSummary, usePlatformHospitals, useCreateHospital, useUpdateHospitalStatus, useEnterHospital } from "./queries";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { registerHospitalSchema, type RegisterHospitalValues } from "./zodSchema";
import { COUNTRIES, COUNTRY_FIELDS, fieldRules } from "./countryRules";
import { enterHospital } from "../auth/session";
import { ConfirmDialog } from "../op/components/ConfirmDialog";

const HOSPITAL_TYPES = ["MULTI_SPECIALITY","SUPER_SPECIALITY","CLINIC","NURSING_HOME","DIAGNOSTIC_CENTRE","OTHER"] as const;

export function PlatformDashboardPage() {
  const navigate = useNavigate();
  const summaryQ = usePlatformSummary();
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const hospitalsQ = usePlatformHospitals({ search: search || undefined, lifecycleStatus: statusFilter || undefined });
  const statusMut = useUpdateHospitalStatus();
  const enterMut = useEnterHospital();
  const createMut = useCreateHospital();
  const [showAdd, setShowAdd] = useState(false);
  const [suspendTarget, setSuspendTarget] = useState<number | null>(null);

  const { register, handleSubmit, watch, formState: { errors }, reset } = useForm<RegisterHospitalValues>({
    resolver: zodResolver(registerHospitalSchema),
    defaultValues: { country: "India" },
  });
  const rules = fieldRules(watch("country"));

  const onAdd = async (vals: RegisterHospitalValues) => {
    const payload: Record<string, unknown> = { ...vals };
    for (const k of Object.keys(payload)) if (payload[k] === "" || payload[k] === undefined) delete payload[k];
    try {
      await createMut.mutateAsync(payload as never);
      setShowAdd(false);
      reset();
    } catch {
      // error shown via createMut.isError
    }
  };

  const onEnter = async (id: number) => {
    try {
      const res = await enterMut.mutateAsync(id);
      enterHospital(res.accessToken);
      navigate("/");
    } catch {
      // error shown via enterMut.isError
    }
  };

  const mutationError = (createMut.error as Error | null)?.message || (statusMut.error as Error | null)?.message || (enterMut.error as Error | null)?.message || null;

  if (summaryQ.isLoading) return <LoadingState label="Loading summary…" />;
  if (summaryQ.isError) return <ErrorState description={String(summaryQ.error)} retry={() => summaryQ.refetch()} />;

  const summary = summaryQ.data;

  return (
    <Box>
      <PageHeader
        title="Platform"
        description="Multi-hospital platform overview"
        actions={<Button variant="primary" onClick={() => setShowAdd((v) => !v)}>{showAdd ? "Close" : "Add hospital"}</Button>}
      />

      {summary && (
        <SimpleGrid columns={{ base: 2, md: 4 }} gap={4} mb={6}>
          <Box data-testid="tile-total" bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg" p={4}>
            <Text fontSize="xs" color="gray.500" textTransform="uppercase">Total hospitals</Text>
            <Text fontSize="2xl" fontWeight="bold">{summary.totalHospitals}</Text>
          </Box>
          <Box data-testid="tile-active" bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg" p={4}>
            <Text fontSize="xs" color="gray.500" textTransform="uppercase">Active</Text>
            <Text fontSize="2xl" fontWeight="bold">{summary.activeHospitals}</Text>
          </Box>
          <Box data-testid="tile-suspended" bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg" p={4}>
            <Text fontSize="xs" color="gray.500" textTransform="uppercase">Suspended</Text>
            <Text fontSize="2xl" fontWeight="bold">{summary.suspendedHospitals}</Text>
          </Box>
          <Box data-testid="tile-pending" bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg" p={4}>
            <Text fontSize="xs" color="gray.500" textTransform="uppercase">Onboarding pending</Text>
            <Text fontSize="2xl" fontWeight="bold">{summary.onboardingPending}</Text>
          </Box>
          <Box data-testid="tile-users" bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg" p={4}>
            <Text fontSize="xs" color="gray.500" textTransform="uppercase">Total users</Text>
            <Text fontSize="2xl" fontWeight="bold">{summary.totalUsers}</Text>
          </Box>
          <Box data-testid="tile-new" bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg" p={4}>
            <Text fontSize="xs" color="gray.500" textTransform="uppercase">New in 30 days</Text>
            <Text fontSize="2xl" fontWeight="bold">{summary.registeredLast30Days}</Text>
          </Box>
        </SimpleGrid>
      )}

      {showAdd && (
        <Box bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg" p={5} mb={6}>
          <Heading size="sm" mb={4}>Add hospital</Heading>
          <VStack as="form" gap={3} align="stretch" onSubmit={handleSubmit(onAdd)}>
            <Text fontWeight="semibold">Hospital details</Text>
            <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
              <FormField label="Hospital name" error={errors.hospitalName?.message} required>
                <TextInput id="add-hospitalName" maxLength={255} {...register("hospitalName")} />
              </FormField>
              <FormField label="Hospital code" error={errors.hospitalCode?.message} helper="Leave blank to auto-generate">
                <TextInput
                  id="add-hospitalCode"
                  maxLength={32}
                  {...register("hospitalCode", {
                    onChange: (e: React.ChangeEvent<HTMLInputElement>) => {
                      const up = e.target.value.toUpperCase();
                      if (e.target.value !== up) e.target.value = up;
                    },
                  })}
                  onInput={(e: React.FormEvent<HTMLInputElement>) => {
                    const t = e.currentTarget;
                    const up = t.value.toUpperCase();
                    if (t.value !== up) t.value = up;
                  }}
                />
              </FormField>
              <FormField label="Hospital type" error={errors.hospitalType?.message}>
                <HimsSelect id="add-hospitalType" {...register("hospitalType")}>
                  <option value="">Select type</option>
                  {HOSPITAL_TYPES.map((t) => (
                    <option key={t} value={t}>{t}</option>
                  ))}
                </HimsSelect>
              </FormField>
              <FormField label="Country" error={errors.country?.message}>
                <HimsSelect id="add-country" {...register("country", { deps: [...COUNTRY_FIELDS] })}>
                  {COUNTRIES.map((c) => (
                    <option key={c} value={c}>{c}</option>
                  ))}
                </HimsSelect>
              </FormField>
              <FormField label="Registration number" error={errors.registrationNo?.message} helper={rules.registrationNo.hint}>
                <TextInput id="add-registrationNo" maxLength={rules.registrationNo.maxLength} {...register("registrationNo")} />
              </FormField>
              <FormField label="Pincode" error={errors.pincode?.message} helper={rules.pincode.hint}>
                <TextInput id="add-pincode" maxLength={rules.pincode.maxLength} {...register("pincode")} />
              </FormField>
              <FormField label="Contact number" error={errors.contactNo?.message} helper={rules.contactNo.hint} required>
                <TextInput id="add-contactNo" type="tel" maxLength={rules.contactNo.maxLength} {...register("contactNo")} />
              </FormField>
              <FormField label="Email" error={errors.email?.message} required>
                <TextInput id="add-email" type="email" maxLength={255} {...register("email")} />
              </FormField>
              <FormField label="City" error={errors.city?.message}>
                <TextInput id="add-city" maxLength={100} {...register("city")} />
              </FormField>
              <FormField label="State" error={errors.state?.message}>
                <TextInput id="add-state" maxLength={100} {...register("state")} />
              </FormField>
              <FormField label="Address" error={errors.addressLine1?.message}>
                <TextInput id="add-addressLine1" maxLength={255} {...register("addressLine1")} />
              </FormField>
              <FormField label="Bed capacity" error={errors.bedCapacity?.message}>
                <TextInput id="add-bedCapacity" inputMode="numeric" maxLength={5} {...register("bedCapacity")} />
              </FormField>
            </SimpleGrid>
            <Text fontWeight="semibold" mt={2}>Administrator account</Text>
            <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
              <FormField label="Admin full name" error={errors.adminFullName?.message} required>
                <TextInput id="add-adminFullName" maxLength={255} {...register("adminFullName")} />
              </FormField>
              <FormField label="Admin username" error={errors.adminUsername?.message} required>
                <TextInput id="add-adminUsername" maxLength={100} {...register("adminUsername")} />
              </FormField>
              <FormField label="Admin password" error={errors.adminPassword?.message} required>
                <TextInput id="add-adminPassword" type="password" {...register("adminPassword")} />
              </FormField>
              <FormField label="Admin email" error={errors.adminEmail?.message}>
                <TextInput id="add-adminEmail" type="email" maxLength={255} {...register("adminEmail")} />
              </FormField>
            </SimpleGrid>
            <Button type="submit" variant="primary" loading={createMut.isPending}>Create hospital</Button>
            {createMut.isError && (
              <Text fontSize="sm" color="red.600">{(createMut.error as Error).message}</Text>
            )}
          </VStack>
        </Box>
      )}

      <HStack gap={3} mb={4}>
        <Input placeholder="Search code or name" value={search} onChange={(e) => setSearch(e.target.value)} maxW="320px" bg="white" />
        <HimsSelect value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} placeholder="All statuses" style={{ maxWidth: "200px" }}>
          <option value="">All statuses</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="SUSPENDED">SUSPENDED</option>
        </HimsSelect>
      </HStack>

      {mutationError && (
        <Text fontSize="sm" color="red.600" mb={2} data-testid="platform-mutation-error">{mutationError}</Text>
      )}

      {hospitalsQ.isLoading ? <LoadingState /> : hospitalsQ.isError ? <ErrorState retry={() => hospitalsQ.refetch()} /> : (
        <Box overflowX="auto" bg="white" borderWidth="1px" borderColor="gray.200" borderRadius="lg">
          <Box as="table" w="full" style={{ borderCollapse: "collapse" }}>
            <Box as="thead" bg="gray.50">
              <tr>
                <th style={{ textAlign: "left", padding: "10px" }}>Code</th>
                <th style={{ textAlign: "left", padding: "10px" }}>Name</th>
                <th style={{ textAlign: "left", padding: "10px" }}>City</th>
                <th style={{ textAlign: "left", padding: "10px" }}>Status</th>
                <th style={{ textAlign: "left", padding: "10px" }}>Onboarding</th>
                <th style={{ textAlign: "left", padding: "10px" }}>Users</th>
                <th style={{ textAlign: "left", padding: "10px" }}>Admin</th>
                <th style={{ textAlign: "left", padding: "10px" }}>Registered</th>
                <th style={{ textAlign: "left", padding: "10px" }}>Actions</th>
              </tr>
            </Box>
            <Box as="tbody">
              {(hospitalsQ.data ?? []).map((h) => (
                <tr key={h.id} data-testid={`hospital-row-${h.id}`} style={{ borderTop: "1px solid #E5E7EB" }}>
                  <td style={{ padding: "10px" }}>{h.code}</td>
                  <td style={{ padding: "10px" }}>{h.name}</td>
                  <td style={{ padding: "10px" }}>{h.city ?? "—"}</td>
                  <td style={{ padding: "10px" }}><StatusBadge tone={h.lifecycleStatus === "ACTIVE" ? "success" : "danger"}>{h.lifecycleStatus}</StatusBadge></td>
                  <td style={{ padding: "10px" }}><Badge colorPalette={h.onboardingStatus === "COMPLETED" ? "green" : "orange"}>{h.onboardingStatus}</Badge></td>
                  <td style={{ padding: "10px" }}>{(h as unknown as Record<string, unknown>).userCount as number ?? "—"}</td>
                  <td style={{ padding: "10px" }}>{(h as unknown as Record<string, unknown>).adminUsername as string ?? "—"}</td>
                  <td style={{ padding: "10px" }}>{h.createdAt ? new Date(h.createdAt as string).toLocaleDateString() : "—"}</td>
                  <td style={{ padding: "10px" }}>
                    <HStack gap={2}>
                      <Button size="xs" variant="primary" onClick={() => onEnter(h.id)} disabled={h.lifecycleStatus === "SUSPENDED" || enterMut.isPending} loading={enterMut.isPending}>Open</Button>
                      {h.lifecycleStatus === "ACTIVE" ? (
                        <Button size="xs" variant="secondary" onClick={() => setSuspendTarget(h.id)} disabled={statusMut.isPending} loading={statusMut.isPending}>Suspend</Button>
                      ) : (
                        <Button size="xs" variant="secondary" onClick={() => statusMut.mutate({ id: h.id, lifecycleStatus: "ACTIVE" })} disabled={statusMut.isPending} loading={statusMut.isPending}>Activate</Button>
                      )}
                    </HStack>
                  </td>
                </tr>
              ))}
            </Box>
          </Box>
          {(hospitalsQ.data ?? []).length === 0 && (
            <Text p={6} textAlign="center" color="gray.500">No hospitals found</Text>
          )}
        </Box>
      )}

      <ConfirmDialog
        open={suspendTarget !== null}
        title="Suspend hospital"
        body="Are you sure you want to suspend this hospital? Users will not be able to log in."
        confirmLabel="Suspend"
        confirmTone="danger"
        busy={statusMut.isPending}
        onCancel={() => setSuspendTarget(null)}
        onConfirm={() => {
          if (suspendTarget !== null) {
            statusMut.mutate({ id: suspendTarget, lifecycleStatus: "SUSPENDED" }, {
              onSuccess: () => setSuspendTarget(null),
              onError: () => setSuspendTarget(null),
            });
          }
        }}
      />
    </Box>
  );
}
