import { z } from "zod";

export const registerHospitalSchema = z.object({
  hospitalName: z.string().min(1, "Hospital name required").max(255),
  hospitalCode: z.string().regex(/^[A-Z0-9_-]{3,32}$/, "3-32 chars A-Z 0-9 _ -").optional().or(z.literal("")),
  hospitalType: z.string().optional().or(z.literal("")),
  bedCapacity: z.preprocess((v) => (v === "" || v == null ? undefined : v), z.coerce.number().int().positive().optional()),
  registrationNo: z.string().optional().or(z.literal("")),
  addressLine1: z.string().optional().or(z.literal("")),
  city: z.string().optional().or(z.literal("")),
  state: z.string().optional().or(z.literal("")),
  country: z.string().optional().or(z.literal("")),
  pincode: z.string().optional().or(z.literal("")),
  contactNo: z.string().min(1, "Contact number required"),
  email: z.string().min(1, "Email required").email("Invalid email"),
  adminFullName: z.string().min(1, "Admin full name required"),
  adminUsername: z.string().min(3, "At least 3 characters").max(100),
  adminPassword: z.string().min(8, "At least 8 characters").max(72),
  adminEmail: z.string().email("Invalid email").optional().or(z.literal("")),
});

export type RegisterHospitalValues = z.infer<typeof registerHospitalSchema>;
