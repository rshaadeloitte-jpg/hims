import { Box, Button, Card, Flex, Heading, HStack, Text, VStack, SimpleGrid } from "@chakra-ui/react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useNavigate, Link } from "react-router-dom";
import { DeloitteLogo } from "../../components/DeloitteIcon";
import { FormField, TextInput } from "../../components/ui/form";
import { registerHospitalSchema, type RegisterHospitalValues } from "./zodSchema";
import { useRegisterHospital } from "./queries";
import { persistToken } from "../auth/session";

export function RegisterHospitalPage() {
  const navigate = useNavigate();
  const mut = useRegisterHospital();
  const { register, handleSubmit, formState: { errors } } = useForm<RegisterHospitalValues>({
    resolver: zodResolver(registerHospitalSchema),
  });

  const onSubmit = async (values: RegisterHospitalValues) => {
    const payload: Record<string, unknown> = { ...values };
    // remove empty optionals so backend generates code etc
    for (const k of Object.keys(payload)) {
      if (payload[k] === "" || payload[k] === undefined) delete payload[k];
    }
    const res = await mut.mutateAsync(payload as never);
    persistToken(res.accessToken);
    navigate("/onboarding", { replace: true });
  };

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
            <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
              <FormField label="Hospital name" error={errors.hospitalName?.message} required>
                <TextInput id="hospitalName" {...register("hospitalName")} />
              </FormField>
              <FormField label="Hospital code" error={errors.hospitalCode?.message} helper="Leave blank to auto-generate">
                <TextInput id="hospitalCode" placeholder="CITYCARE" {...register("hospitalCode")} />
              </FormField>
              <FormField label="Contact number" error={errors.contactNo?.message} required>
                <TextInput id="contactNo" {...register("contactNo")} />
              </FormField>
              <FormField label="Email" error={errors.email?.message} required>
                <TextInput id="email" type="email" {...register("email")} />
              </FormField>
              <FormField label="City" error={errors.city?.message}>
                <TextInput id="city" {...register("city")} />
              </FormField>
              <FormField label="State" error={errors.state?.message}>
                <TextInput id="state" {...register("state")} />
              </FormField>
              <FormField label="Address" error={errors.addressLine1?.message}>
                <TextInput id="addressLine1" {...register("addressLine1")} />
              </FormField>
              <FormField label="Bed capacity" error={errors.bedCapacity?.message}>
                <TextInput id="bedCapacity" type="number" {...register("bedCapacity")} />
              </FormField>
            </SimpleGrid>

            <Box borderTop="1px solid" borderColor="gray.200" pt={4} mt={2}>
              <Text fontWeight="semibold" mb={3}>Admin account</Text>
              <SimpleGrid columns={{ base: 1, md: 2 }} gap={4}>
                <FormField label="Full name" error={errors.adminFullName?.message} required>
                  <TextInput id="adminFullName" {...register("adminFullName")} />
                </FormField>
                <FormField label="Username" error={errors.adminUsername?.message} required>
                  <TextInput id="adminUsername" {...register("adminUsername")} />
                </FormField>
                <FormField label="Password" error={errors.adminPassword?.message} required>
                  <TextInput id="adminPassword" type="password" {...register("adminPassword")} />
                </FormField>
                <FormField label="Admin email" error={errors.adminEmail?.message}>
                  <TextInput id="adminEmail" type="email" {...register("adminEmail")} />
                </FormField>
              </SimpleGrid>
            </Box>

            <Button type="submit" variant="primary" w="full" loading={mut.isPending} loadingText="Registering…">
              Register hospital
            </Button>
            {mut.isError && (
              <Text fontSize="sm" color="red.600" textAlign="center">
                Registration failed. Check inputs.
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
