package com.hims.iam.application;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hims.iam.application.exceptions.InvalidRequestException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Map;

/**
 * Per-country formats for a hospital's registration number, contact number and postal code.
 * country-rules.json is the same file as the frontend's countryRules.json: change both together.
 */
final class CountryRules {

    record FieldRule(String pattern, int maxLength, String hint) {}

    /** The "" entry holds the caps for anything a country does not define, and for no country at all. */
    static final Map<String, Map<String, FieldRule>> RULES = load();

    private CountryRules() {}

    /** Returns the country unchanged, or throws when it is not a listed name. */
    static String requireListed(String country) {
        if (country != null && !RULES.containsKey(country)) {
            throw new InvalidRequestException("IAM003", "Validation failed: country must be a listed country name, e.g. India");
        }
        return country;
    }

    /** Returns the value trimmed and upper-cased, or throws when it breaks the country's format. */
    static String normalize(String country, String field, String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        Map<String, FieldRule> anyCountry = RULES.get("");
        FieldRule rule = RULES.getOrDefault(country, anyCountry).getOrDefault(field, anyCountry.get(field));
        if (!normalized.matches(rule.pattern())) {
            String where = country == null || country.isBlank() ? "this country" : country;
            throw new InvalidRequestException("IAM003",
                    "Validation failed: " + field + " is not valid for " + where + ". " + rule.hint());
        }
        return normalized;
    }

    private static Map<String, Map<String, FieldRule>> load() {
        try (InputStream in = CountryRules.class.getResourceAsStream("/country-rules.json")) {
            return new ObjectMapper().readValue(in, new TypeReference<>() {});
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
