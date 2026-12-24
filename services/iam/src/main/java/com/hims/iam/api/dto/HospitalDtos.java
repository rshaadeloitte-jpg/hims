package com.hims.iam.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class HospitalDtos {

    private HospitalDtos() {}

    /** registrationNo, country, pincode and contactNo are checked per country in the service (CountryRules). */
    public record RegisterHospitalRequest(
            @NotBlank @Size(max = 255) String hospitalName,
            @Pattern(regexp = "^(|[A-Za-z0-9_-]{3,32})$", message = "hospitalCode must match A-Z 0-9 _ -") String hospitalCode,
            @Size(max = 64) String hospitalType,
            @Min(1) @Max(99999) Integer bedCapacity,
            String registrationNo,
            @Size(max = 255) String addressLine1,
            @Size(max = 100) String city,
            @Size(max = 100) String state,
            String country,
            String pincode,
            @NotBlank String contactNo,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 255) String adminFullName,
            @NotBlank @Size(min = 3, max = 100) String adminUsername,
            @NotBlank @Size(min = 8, max = 72) String adminPassword,
            @Size(max = 255) String adminEmail) {}

    public record HospitalView(
            Long id,
            String code,
            String name,
            String hospitalType,
            Integer bedCapacity,
            String registrationNo,
            String addressLine1,
            String city,
            String state,
            String country,
            String pincode,
            String contactNo,
            String email,
            String lifecycleStatus,
            String onboardingStatus,
            Integer onboardingStep,
            Instant createdAt) {}

    public record RegisterHospitalResponse(
            HospitalView hospital,
            Long adminUserId,
            String adminUsername,
            String accessToken,
            String tokenType,
            long expiresInSeconds) {}

    public record UpdateHospitalRequest(
            @Size(max = 255) String name,
            @Size(max = 64) String hospitalType,
            @Min(1) @Max(99999) Integer bedCapacity,
            String registrationNo,
            @Size(max = 255) String addressLine1,
            @Size(max = 100) String city,
            @Size(max = 100) String state,
            String country,
            String pincode,
            String contactNo,
            @Email @Size(max = 255) String email) {}

    public record OnboardingRequest(Integer step, Boolean completed) {}

    public record PlatformHospitalRow(
            Long id,
            String code,
            String name,
            String hospitalType,
            Integer bedCapacity,
            String registrationNo,
            String addressLine1,
            String city,
            String state,
            String country,
            String pincode,
            String contactNo,
            String email,
            String lifecycleStatus,
            String onboardingStatus,
            Integer onboardingStep,
            Instant createdAt,
            long userCount,
            String adminUsername) {}

    public record PlatformSummary(
            long totalHospitals,
            long activeHospitals,
            long suspendedHospitals,
            long onboardingCompleted,
            long onboardingPending,
            long totalUsers,
            long registeredLast30Days) {}

    public record StatusUpdateRequest(
            @NotBlank String lifecycleStatus) {}
}
