import { z } from "zod";
import { COUNTRY_FIELDS, fieldRules } from "./countryRules";

// Caps match the ihms_iam column sizes.
const text = (max: number) => z.string().trim().max(max, `At most ${max} characters`);

const profileFields = {
  hospitalType: z.string().optional().or(z.literal("")),
  bedCapacity: z.preprocess(
    (v) => (v === "" || v == null ? undefined : v),
    z.coerce.number({ invalid_type_error: "Enter a whole number" }).int().positive().max(99999).optional(),
  ),
  registrationNo: z.string().trim().toUpperCase().optional(),
  addressLine1: text(255).optional(),
  city: text(100).optional(),
  state: text(100).optional(),
  country: z.string().optional(),
  pincode: z.string().trim().toUpperCase().optional(),
};

function checkCountryFormats(
  values: { country?: string; registrationNo?: string; contactNo?: string; pincode?: string },
  ctx: z.RefinementCtx,
) {
  const rules = fieldRules(values.country);
  for (const field of COUNTRY_FIELDS) {
    const value = values[field];
    if (value && !new RegExp(`^(?:${rules[field].pattern})$`).test(value)) {
      ctx.addIssue({
        code: "custom",
        path: [field],
        message: `Not valid for ${values.country || "this country"}. ${rules[field].hint}`,
      });
    }
  }
}

export const registerHospitalSchema = z
  .object({
    ...profileFields,
    hospitalName: text(255).min(1, "Hospital name required"),
    hospitalCode: z.string().regex(/^[A-Z0-9_-]{3,32}$/, "3-32 chars A-Z 0-9 _ -").optional().or(z.literal("")),
    contactNo: z.string().trim().min(1, "Contact number required"),
    email: text(255).min(1, "Email required").email("Invalid email"),
    adminFullName: text(255).min(1, "Admin full name required"),
    adminUsername: z.string().min(3, "At least 3 characters").max(100),
    adminPassword: z.string().min(8, "At least 8 characters").max(72),
    adminEmail: text(255).email("Invalid email").optional().or(z.literal("")),
  })
  .superRefine(checkCountryFormats);

export type RegisterHospitalValues = z.infer<typeof registerHospitalSchema>;

/** Onboarding step 1: the same limits, but older hospitals may have no contact details yet. */
export const hospitalProfileSchema = z
  .object({
    ...profileFields,
    name: text(255).min(1, "Hospital name is required"),
    contactNo: z.string().trim().optional(),
    email: text(255).email("Invalid email").optional().or(z.literal("")),
  })
  .superRefine(checkCountryFormats);
