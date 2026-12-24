import data from "./countryRules.json";

/*
 * Hospital field formats per country. iam enforces an identical copy (country-rules.json): change both together.
 * Phone rules come from Google libphonenumber, postal patterns from Google libaddressinput (CC BY 4.0).
 * registrationNo is listed only for countries that publish one national hospital ID format.
 */
export const COUNTRY_FIELDS = ["registrationNo", "contactNo", "pincode"] as const;

type FieldRules = Record<(typeof COUNTRY_FIELDS)[number], { pattern: string; maxLength: number; hint: string }>;

// The "" entry holds the caps for anything a country does not define, and for no country at all.
const { "": anyCountry, ...byCountry } = data as Record<string, Partial<FieldRules>>;

export const COUNTRIES = Object.keys(byCountry);

export function fieldRules(country = ""): FieldRules {
  return { ...anyCountry, ...byCountry[country] } as FieldRules;
}
