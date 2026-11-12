import { useState } from "react";
import { Box, Button, Heading, HStack, SimpleGrid, Text, Input, VStack, Badge } from "@chakra-ui/react";
import { useNavigate } from "react-router-dom";
import { PageHeader, StatusBadge, LoadingState, ErrorState } from "../../components/ui";
import { FormField, TextInput } from "../../components/ui/form";
import { usePlatformSummary, usePlatformHospitals, useCreateHospital, useUpdateHospitalStatus, useEnterHospital } from "./queries";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { registerHospitalSchema, type RegisterHospitalValues } from "./zodSchema";
import { enterHospital } from "../auth/session";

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

  const { register, handleSubmit, formState: { errors }, reset } = useForm<RegisterHospitalValues>({
    resolver: zodResolver(registerHospitalSchema),
  });

  const onAdd = async (vals: RegisterHospitalValues) => {
    const payload: Record<string, unknown> = { ...vals };
    for (const k of Object.keys(payload)) if (payload[k] === "" || payload[k] === undefined) delete payload[k];
    await createMut.mutateAsync(payload as never);
    setShowAdd(false);
    reset();
  };

  const onEnter = async (id: number) => {
    const res = await enterMut.mutateAsync(id);
    enterHospital(res.accessToken);
    navigate("/");
  };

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
            <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
              <FormField label="Hospital name" error={errors.hospitalName?.message} required>
                <TextInput id="add-hospitalName" {...register("hospitalName")} />
              </FormField>
              <FormField label="Hospital code" error={errors.hospitalCode?.message}>
                <TextInput id="add-hospitalCode" {...register("hospitalCode")} />
              </FormField>
              <FormField label="Contact number" error={errors.contactNo?.message} required>
                <TextInput id="add-contactNo" {...register("contactNo")} />
              </FormField>
              <FormField label="Email" error={errors.email?.message} required>
                <TextInput id="add-email" type="email" {...register("email")} />
              </FormField>
              <FormField label="Admin full name" error={errors.adminFullName?.message} required>
                <TextInput id="add-adminFullName" {...register("adminFullName")} />
              </FormField>
              <FormField label="Admin username" error={errors.adminUsername?.message} required>
                <TextInput id="add-adminUsername" {...register("adminUsername")} />
              </FormField>
              <FormField label="Admin password" error={errors.adminPassword?.message} required>
                <TextInput id="add-adminPassword" type="password" {...register("adminPassword")} />
              </FormField>
            </SimpleGrid>
            <Button type="submit" variant="primary" loading={createMut.isPending}>Create hospital</Button>
          </VStack>
        </Box>
      )}

      <HStack gap={3} mb={4}>
        <Input placeholder="Search code or name" value={search} onChange={(e) => setSearch(e.target.value)} maxW="320px" bg="white" />
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} style={{ padding: "8px", borderRadius: 6, border: "1px solid #E5E7EB" }}>
          <option value="">All statuses</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="SUSPENDED">SUSPENDED</option>
        </select>
      </HStack>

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
                  <td style={{ padding: "10px" }}>{h.userCount ?? "—"}</td>
                  <td style={{ padding: "10px" }}>{h.adminUsername ?? "—"}</td>
                  <td style={{ padding: "10px" }}>{h.createdAt ? new Date(h.createdAt).toLocaleDateString() : "—"}</td>
                  <td style={{ padding: "10px" }}>
                    <HStack gap={2}>
                      <Button size="xs" variant="primary" onClick={() => onEnter(h.id)}>Open</Button>
                      {h.lifecycleStatus === "ACTIVE" ? (
                        <Button size="xs" variant="secondary" onClick={() => statusMut.mutate({ id: h.id, lifecycleStatus: "SUSPENDED" })}>Suspend</Button>
                      ) : (
                        <Button size="xs" variant="secondary" onClick={() => statusMut.mutate({ id: h.id, lifecycleStatus: "ACTIVE" })}>Activate</Button>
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
    </Box>
  );
}
