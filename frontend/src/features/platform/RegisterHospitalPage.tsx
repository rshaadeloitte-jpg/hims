import { Box, Button, Card, Flex, Heading, HStack, Text, VStack, SimpleGrid } from "@chakra-ui/react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useNavigate, Link } from "react-router-dom";
import { DeloitteLogo } from "../../components/DeloitteIcon";
import { FormField, TextInput } from "../../components/ui/form";
import { HimsSelect } from "../../components/ui";
import { registerHospitalSchema, type RegisterHospitalValues } from "./zodSchema";
import { COUNTRIES, COUNTRY_FIELDS, fieldRules } from "./countryRules";
import { useRegisterHospital } from "./queries";
import { persistToken } from "../auth/session";

const HOSPITAL_TYPES = ["MULTI_SPECIALITY","SUPER_SPECIALITY","CLINIC","NURSING_HOME","DIAGNOSTIC_CENTRE","OTHER"] as const;

export function RegisterHospitalPage() {
  const navigate = useNavigate();
  const mut = useRegisterHospital();
  const { register, handleSubmit, watch, formState: { errors } } = useForm<RegisterHospitalValues>({
    resolver: zodResolver(registerHospitalSchema),
    defaultValues: { country: "India" },
  });
  const rules = fieldRules(watch("country"));

  const onSubmit = async (values: RegisterHospitalValues) => {
    const payload: Record<string, unknown> = { ...values };
    for (const k of Object.keys(payload)) {
      if (payload[k] === "" || payload[k] === undefined) delete payload[k];
    }
    try {
      const res = await mut.mutateAsync(payload as never);
      persistToken(res.accessToken);
      navigate("/onboarding", { replace: true });
    } catch {
      // error is shown via mut.isError
    }
  };

  const errorMessage = mut.error ? (mut.error as Error).message : null;

  return (
    <Flex minH="100vh" align="center" justify="center" py={10} px={4}>
      <Card.Root w="full" maxW="2xl" bg="white" boxShadow="md">
        <Card.Body p={8}>
          <HStack gap={3} mb={6}>
            <DeloitteLogo size={36} />
            <VStack gap={0} align="flex-start" lineHeight={1.2}>
              <Heading as="h1" size="lg" color="black" m={0}>Register your hospital</Heading>
              <Text fontSize="sm" color="gray.600" m={0}>Create hospital and first admin account</Text>
            </VStack>
          </HStack>

          <VStack as="form" gap={4} align="stretch" onSubmit={handleSubmit(onSubmit)}>
            <Text fontWeight="semibold">Hospital details</Text>
            <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
              <FormField label="Hospital name" error={errors.hospitalName?.message} required>
                <TextInput id="hospitalName" maxLength={255} {...register("hospitalName")} />
              </FormField>
              <FormField label="Hospital code" error={errors.hospitalCode?.message} helper="Leave blank to auto-generate">
                <TextInput
                  id="hospitalCode"
                  placeholder="CITYCARE"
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
                <HimsSelect id="hospitalType" {...register("hospitalType")}>
                  <option value="">Select type</option>
                  {HOSPITAL_TYPES.map((t) => (
                    <option key={t} value={t}>{t}</option>
                  ))}
                </HimsSelect>
              </FormField>
              <FormField label="Country" error={errors.country?.message}>
                <HimsSelect id="country" {...register("country", { deps: [...COUNTRY_FIELDS] })}>
                  {COUNTRIES.map((c) => (
                    <option key={c} value={c}>{c}</option>
                  ))}
                </HimsSelect>
              </FormField>
              <FormField label="Registration number" error={errors.registrationNo?.message} helper={rules.registrationNo.hint}>
                <TextInput id="registrationNo" maxLength={rules.registrationNo.maxLength} {...register("registrationNo")} />
              </FormField>
              <FormField label="Contact number" error={errors.contactNo?.message} helper={rules.contactNo.hint} required>
                <TextInput id="contactNo" type="tel" maxLength={rules.contactNo.maxLength} {...register("contactNo")} />
              </FormField>
              <FormField label="Email" error={errors.email?.message} required>
                <TextInput id="email" type="email" maxLength={255} {...register("email")} />
              </FormField>
              <FormField label="City" error={errors.city?.message}>
                <TextInput id="city" maxLength={100} {...register("city")} />
              </FormField>
              <FormField label="State" error={errors.state?.message}>
                <TextInput id="state" maxLength={100} {...register("state")} />
              </FormField>
              <FormField label="Pincode" error={errors.pincode?.message} helper={rules.pincode.hint}>
                <TextInput id="pincode" maxLength={rules.pincode.maxLength} {...register("pincode")} />
              </FormField>
              <FormField label="Address" error={errors.addressLine1?.message}>
                <TextInput id="addressLine1" maxLength={255} {...register("addressLine1")} />
              </FormField>
              <FormField label="Bed capacity" error={errors.bedCapacity?.message}>
                <TextInput id="bedCapacity" inputMode="numeric" maxLength={5} {...register("bedCapacity")} />
              </FormField>
            </SimpleGrid>

            <Box borderTop="1px solid" borderColor="gray.200" pt={4} mt={2}>
              <Text fontWeight="semibold" mb={3}>Administrator account</Text>
              <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
                <FormField label="Full name" error={errors.adminFullName?.message} required>
                  <TextInput id="adminFullName" maxLength={255} {...register("adminFullName")} />
                </FormField>
                <FormField label="Username" error={errors.adminUsername?.message} required>
                  <TextInput id="adminUsername" maxLength={100} {...register("adminUsername")} />
                </FormField>
                <FormField label="Password" error={errors.adminPassword?.message} required>
                  <TextInput id="adminPassword" type="password" {...register("adminPassword")} />
                </FormField>
                <FormField label="Admin email" error={errors.adminEmail?.message}>
                  <TextInput id="adminEmail" type="email" maxLength={255} {...register("adminEmail")} />
                </FormField>
              </SimpleGrid>
            </Box>

            <Button type="submit" variant="primary" w="full" loading={mut.isPending} loadingText="Registering…">
              Register hospital
            </Button>
            {mut.isError && (
              <Text fontSize="sm" color="red.600" textAlign="center">
                {errorMessage || "Registration failed. Check inputs."}
              </Text>
            )}
            <Text fontSize="sm" textAlign="center">
              Already have an account? <Link to="/auth/login">Sign in</Link>
            </Text>
          </VStack>
        </Card.Body>
      </Card.Root>
    </Flex>
  );
}
