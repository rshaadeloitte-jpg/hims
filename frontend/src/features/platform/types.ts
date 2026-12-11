export interface HospitalView {
  id: number;
  code: string;
  name: string;
  hospitalType?: string | null;
  bedCapacity?: number | null;
  registrationNo?: string | null;
  addressLine1?: string | null;
  city?: string | null;
  state?: string | null;
  country?: string | null;
  pincode?: string | null;
  contactNo?: string | null;
  email?: string | null;
  lifecycleStatus: string;
  onboardingStatus: string;
  onboardingStep: number;
  createdAt?: string | null;
  userCount?: number;
  adminUsername?: string | null;
}

export interface PlatformSummary {
  totalHospitals: number;
  activeHospitals: number;
  suspendedHospitals: number;
  onboardingCompleted: number;
  onboardingPending: number;
  totalUsers: number;
  registeredLast30Days: number;
}

export interface RegisterHospitalRequest {
  hospitalName: string;
  hospitalCode?: string;
  hospitalType?: string;
  bedCapacity?: number;
  registrationNo?: string;
  addressLine1?: string;
  city?: string;
  state?: string;
  country?: string;
  pincode?: string;
  contactNo: string;
  email: string;
  adminFullName: string;
  adminUsername: string;
  adminPassword: string;
  adminEmail?: string;
}

export interface RegisterHospitalResponse {
  hospital: HospitalView;
  adminUserId: number;
  adminUsername: string;
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
}
