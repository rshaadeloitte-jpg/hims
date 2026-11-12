export interface User {
  userId?: number;
  id?: number;
  username: string;
  fullName?: string;
  email?: string;
  mobileNo?: string;
  storeId?: number;
  wardId?: number;
  departmentId?: number;
  isActive?: boolean;
  status?: boolean | string;
  roles?: string[];
}

export interface Role {
  roleId: number;
  roleName: string;
  description?: string;
  isActive: boolean;
}

export interface RolePermission {
  roleId: number;
  moduleId: number;
  moduleName: string;
  permissions: string[];
}

export interface Permission {
  permissionId: number;
  permissionName: string;
  module: string;
  description?: string;
}

export interface NotificationTemplate {
  templateId: number;
  templateCode?: string;
  name?: string;
  eventType?: string;
  channel: 'SMS' | 'EMAIL' | 'WHATSAPP' | 'PUSH';
  subject?: string;
  bodyTemplate?: string;
  template?: string;
  isActive: boolean;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken?: string;
  expiresIn?: number;
  tokenType?: string;
  expiresInSeconds?: number;
  userId?: number;
  username?: string;
  roles?: string[];
  fullName?: string | null;
  unitId?: number | null;
  hospitalName?: string | null;
  hospitalCode?: string | null;
  onboardingCompleted?: boolean | null;
}

export interface LoginResponse extends AuthTokens {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  userId: number;
  username: string;
  roles: string[];
  fullName: string | null;
  unitId: number | null;
  hospitalName: string | null;
  hospitalCode: string | null;
  onboardingCompleted: boolean | null;
}
