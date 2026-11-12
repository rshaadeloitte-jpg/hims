import { useRef, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import {
  Box,
  Button,
  Card,
  Flex,
  Heading,
  HStack,
  Text,
  VStack,
} from '@chakra-ui/react';
import { DeloitteLogo } from '../../components/DeloitteIcon';
import { FormField, TextInput } from '../../components/ui/form';
import { useLogin, useGenerateOtp, useVerifyOtp } from './queries';
import { getSessionClaims, isSessionValid, persistToken } from './session';
import { loginSchema, otpVerifySchema } from './zodSchema';
import type { LoginValues, OtpVerifyValues } from './zodSchema';

type AuthMode = 'credentials' | 'otp';

export function sanitizeRedirectPath(from: unknown): string {
  let path: string | undefined;

  if (typeof from === 'string') {
    path = from;
  } else if (
    from &&
    typeof from === 'object' &&
    'pathname' in from &&
    typeof (from as { pathname: unknown }).pathname === 'string'
  ) {
    const loc = from as { pathname: string; search?: string; hash?: string };
    path = `${loc.pathname}${loc.search ?? ''}${loc.hash ?? ''}`;
  }

  // Only accept internal paths starting with a single "/" to prevent open redirects
  if (path && path.startsWith('/') && !path.startsWith('//') && !path.startsWith('/\\')) {
    return path;
  }

  return '/';
}

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();

  const [mode, setMode] = useState<AuthMode>('credentials');
  // Destination chosen from the login response; read by the signed-in redirect below.
  const postLoginPath = useRef<string | null>(null);
  const [otpMobile, setOtpMobile] = useState('');
  const login = useLogin();
  const generateOtp = useGenerateOtp();
  const verifyOtp = useVerifyOtp();

  const { register, handleSubmit, formState: { errors } } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
  });

  const { register: regOtp, handleSubmit: submitOtp, watch: watchOtp, formState: { errors: otpErrors } } = useForm<OtpVerifyValues>({
    resolver: zodResolver(otpVerifySchema),
  });

  const otpCode = watchOtp('otp');

  if (isSessionValid()) {
    // Also reached right after a successful sign-in (the token is persisted before
    // navigate() runs), so a super admin outside a hospital must land on /platform here too.
    const claims = getSessionClaims();
    const platformUser =
      claims?.unitId == null && (claims?.roles ?? []).some((r) => r.toLowerCase() === 'superadmin');
    return <Navigate to={postLoginPath.current ?? (platformUser ? '/platform' : '/')} replace />;
  }

  const destination = sanitizeRedirectPath(
    (location.state as { from?: unknown } | null)?.from,
  );

  function resolvePostLoginDestination(res: { roles?: string[] | null; unitId?: number | null; onboardingCompleted?: boolean | null }): string {
    const roles = (res.roles ?? []).map((r) => String(r).toLowerCase());
    const isSuper = roles.includes("superadmin");
    if (isSuper && (res.unitId == null)) return "/platform";
    if (res.onboardingCompleted === false) return "/onboarding";
    return destination;
  }

  const onCredentialLogin = async (data: LoginValues) => {
    try {
      const tokens = await login.mutateAsync(data);
      postLoginPath.current = resolvePostLoginDestination(tokens as never);
      persistToken(tokens.accessToken);
      navigate(postLoginPath.current, { replace: true });
    } catch (e) { /* error displayed below */ }
  };

  const onSendOtp = async (mobileNo: string) => {
    setOtpMobile(mobileNo);
    await generateOtp.mutateAsync({ mobileNo });
  };

  const onVerifyOtpSubmit = async (data: OtpVerifyValues) => {
    try {
      const tokens = await verifyOtp.mutateAsync(data);
      postLoginPath.current = resolvePostLoginDestination(tokens as never);
      persistToken(tokens.accessToken);
      navigate(postLoginPath.current, { replace: true });
    } catch (e) { /* error displayed below */ }
  };

  return (
    <Flex minH="100vh" align="center" justify="center" py={10}>
      <Card.Root w="full" maxW="md" bg="white" boxShadow="md">
        <Card.Body p={8}>
          <HStack gap={3} mb={6}>
            <DeloitteLogo size={36} />
            <VStack gap={0} align="flex-start" lineHeight={1.2}>
              <Heading as="h1" size="lg" color="black" m={0}>
                HIMS
              </Heading>
              <Text fontSize="sm" color="gray.600" m={0}>
                Hospital Information Management System
              </Text>
            </VStack>
          </HStack>

          <HStack
            bg="gray.100"
            p={1}
            mb={6}
            borderRadius="lg"
            role="group"
            aria-label="Login method"
            gap={0}
          >
            <Button
              flex={1}
              size="sm"
              variant={mode === 'credentials' ? 'secondary' : 'ghost'}
              boxShadow={mode === 'credentials' ? 'sm' : undefined}
              bg={mode === 'credentials' ? 'white' : undefined}
              onClick={() => setMode('credentials')}
            >
              Username &amp; Password
            </Button>
            <Button
              flex={1}
              size="sm"
              variant={mode === 'otp' ? 'secondary' : 'ghost'}
              boxShadow={mode === 'otp' ? 'sm' : undefined}
              bg={mode === 'otp' ? 'white' : undefined}
              onClick={() => setMode('otp')}
            >
              OTP Login
            </Button>
          </HStack>

          {mode === 'credentials' ? (
            <VStack
              as="form"
              gap={4}
              align="stretch"
              onSubmit={handleSubmit(onCredentialLogin)}
            >
              <FormField label="Username" error={errors.username?.message} required>
                <TextInput
                  id="username"
                  type="text"
                  autoComplete="username"
                  {...register('username')}
                />
              </FormField>
              <FormField label="Password" error={errors.password?.message} required>
                <TextInput
                  id="password"
                  type="password"
                  autoComplete="current-password"
                  {...register('password')}
                />
              </FormField>
              <Button
                type="submit"
                variant="primary"
                w="full"
                loading={login.isPending}
                loadingText="Signing in…"
              >
                Sign In
              </Button>
              {login.isError && (
                <Text fontSize="sm" color="red.600" textAlign="center">
                  Login failed. Check credentials.
                </Text>
              )}
              <Text fontSize="sm" textAlign="center">
                <Link to="/register-hospital">Register your hospital</Link>
              </Text>
            </VStack>
          ) : (
            <VStack gap={4} align="stretch">
              {!otpMobile ? (
                <VStack
                  as="form"
                  gap={4}
                  align="stretch"
                  onSubmit={handleSubmit((d) => onSendOtp(d.username))}
                >
                  <FormField label="Mobile Number" required>
                    <TextInput
                      id="mobile-otp"
                      type="tel"
                      placeholder="9876543210"
                    />
                  </FormField>
                  <Button
                    type="submit"
                    variant="primary"
                    w="full"
                    loading={generateOtp.isPending}
                    loadingText="Sending…"
                  >
                    Send OTP
                  </Button>
                  {generateOtp.isError && (
                    <Text fontSize="sm" color="red.600" textAlign="center">
                      Could not send OTP. Try again.
                    </Text>
                  )}
                </VStack>
              ) : (
                <VStack
                  as="form"
                  gap={4}
                  align="stretch"
                  onSubmit={submitOtp(onVerifyOtpSubmit)}
                >
                  <Text fontSize="sm" color="gray.600">
                    OTP sent to <Box as="strong" color="black">{otpMobile}</Box>
                  </Text>
                  <FormField label="Enter OTP" error={otpErrors.otp?.message} required>
                    <TextInput
                      id="otp"
                      type="text"
                      inputMode="numeric"
                      maxLength={6}
                      placeholder="000000"
                      textAlign="center"
                      fontFamily="mono"
                      letterSpacing="0.5em"
                      {...regOtp('otp')}
                    />
                  </FormField>
                  <Button
                    type="submit"
                    variant="primary"
                    w="full"
                    disabled={verifyOtp.isPending || (otpCode?.length ?? 0) !== 6}
                    loading={verifyOtp.isPending}
                    loadingText="Verifying…"
                  >
                    Verify &amp; Sign In
                  </Button>
                  {verifyOtp.isError && (
                    <Text fontSize="sm" color="red.600" textAlign="center">
                      Invalid OTP. Try again.
                    </Text>
                  )}
                </VStack>
              )}
            </VStack>
          )}
        </Card.Body>
      </Card.Root>
    </Flex>
  );
}
