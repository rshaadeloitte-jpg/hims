package com.hims.iam.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class HospitalDtos {

    private HospitalDtos() {}

    public record RegisterHospitalRequest(
            @NotBlank @Size(max = 255) String hospitalName,
            @Pattern(regexp = "^(|[A-Za-z0-9_-]{3,32})$", message = "hospitalCode must match A-Z 0-9 _ -") String hospitalCode,
            String hospitalType,
            Integer bedCapacity,
            String registrationNo,
            String addressLine1,
            String city,
            String state,
            String country,
            String pincode,
            @NotBlank String contactNo,
            @NotBlank @Email String email,
            @NotBlank String adminFullName,
            @NotBlank @Size(min = 3, max = 100) String adminUsername,
            @NotBlank @Size(min = 8, max = 72) String adminPassword,
            String adminEmail) {}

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
            String email) {}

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
