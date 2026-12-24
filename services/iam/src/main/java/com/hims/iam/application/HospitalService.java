package com.hims.iam.application;

import com.hims.iam.api.dto.AuthDtos.LoginResponse;
import com.hims.iam.api.dto.HospitalDtos.HospitalView;
import com.hims.iam.api.dto.HospitalDtos.PlatformHospitalRow;
import com.hims.iam.api.dto.HospitalDtos.PlatformSummary;
import com.hims.iam.api.dto.HospitalDtos.RegisterHospitalRequest;
import com.hims.iam.api.dto.HospitalDtos.RegisterHospitalResponse;
import com.hims.iam.application.exceptions.InvalidRequestException;
import com.hims.iam.application.exceptions.ResourceNotFoundException;
import com.hims.iam.domain.model.Hospital;
import com.hims.iam.domain.model.UserDetail;
import com.hims.iam.domain.model.UserRole;
import com.hims.iam.domain.model.UserRoleMaster;
import com.hims.iam.domain.repository.HospitalRepository;
import com.hims.iam.domain.repository.UserDetailRepository;
import com.hims.iam.domain.repository.UserRoleMasterRepository;
import com.hims.iam.domain.repository.UserRoleRepository;
import com.hims.iam.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class HospitalService {

    private final HospitalRepository hospitalRepository;
    private final UserDetailRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserRoleMasterRepository roleMasterRepository;
    private final JwtTokenService jwtTokenService;
    private final PasswordEncoder passwordEncoder;

    public HospitalService(HospitalRepository hospitalRepository,
                           UserDetailRepository userRepository,
                           UserRoleRepository userRoleRepository,
                           UserRoleMasterRepository roleMasterRepository,
                           JwtTokenService jwtTokenService,
                           PasswordEncoder passwordEncoder) {
        this.hospitalRepository = hospitalRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleMasterRepository = roleMasterRepository;
        this.jwtTokenService = jwtTokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RegisterHospitalResponse register(RegisterHospitalRequest request) {
        String code = request.hospitalCode();
        if (code == null || code.isBlank()) {
            code = generateCode(request.hospitalName());
        }
        code = code.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("^[A-Z0-9_-]{3,32}$")) {
            throw new InvalidRequestException("IAM003", "Validation failed: hospitalCode must be 3-32 chars A-Z 0-9 _ -");
        }
        final String finalCode = code;
        hospitalRepository.findByCodeIgnoreCase(finalCode).ifPresent(h -> {
            throw new InvalidRequestException("IAM010", "Hospital code already exists: " + finalCode);
        });
        String adminUsername = request.adminUsername().trim();
        userRepository.findByUsernameIgnoreCase(adminUsername).ifPresent(u -> {
            throw new InvalidRequestException("IAM005", "Username already exists: " + adminUsername);
        });

        Hospital hospital = new Hospital();
        hospital.setCode(finalCode);
        hospital.setName(request.hospitalName().trim());
        hospital.setHospitalType(request.hospitalType());
        hospital.setBedCapacity(request.bedCapacity());
        String country = CountryRules.requireListed(request.country());
        hospital.setCountry(country);
        hospital.setRegistrationNo(CountryRules.normalize(country, "registrationNo", request.registrationNo()));
        hospital.setAddressLine1(request.addressLine1());
        hospital.setCity(request.city());
        hospital.setState(request.state());
        hospital.setPincode(CountryRules.normalize(country, "pincode", request.pincode()));
        hospital.setContactNo(CountryRules.normalize(country, "contactNo", request.contactNo()));
        hospital.setEmail(request.email());
        hospital.setLifecycleStatus("ACTIVE");
        hospital.setOnboardingStatus("PENDING");
        hospital.setOnboardingStep(0);
        hospital.setStatus(Boolean.TRUE);
        Timestamp now = Timestamp.from(Instant.now());
        hospital.setAddedDatetime(now);
        hospital.setUpdatedDatetime(now);
        hospital = hospitalRepository.save(hospital);

        UserDetail user = new UserDetail();
        user.setUsername(adminUsername);
        user.setPasswordHash(passwordEncoder.encode(request.adminPassword()));
        String adminEmail = request.adminEmail() != null && !request.adminEmail().isBlank() ? request.adminEmail().trim() : request.email();
        user.setEmail(adminEmail);
        user.setFullName(request.adminFullName());
        user.setUnitId(hospital.getId());
        user.setStatus(Boolean.TRUE);
        user.setAddedBy(1L);
        user.setAddedDatetime(now);
        user.setUpdatedBy(1L);
        user.setUpdatedDatetime(now);
        user = userRepository.save(user);

        UserRoleMaster adminRole = roleMasterRepository.findByCodeIgnoreCase("admin")
                .orElseThrow(() -> new ResourceNotFoundException("IAM007", "Role not found: admin"));
        UserRole grant = new UserRole();
        grant.setUserId(user.getId());
        grant.setRoleId(adminRole.getId());
        grant.setUnitId(hospital.getId());
        grant.setStatus(Boolean.TRUE);
        grant.setAddedBy(user.getId());
        grant.setAddedDatetime(now);
        grant.setUpdatedBy(user.getId());
        grant.setUpdatedDatetime(now);
        userRoleRepository.save(grant);

        List<String> roles = List.of("admin");
        String token = jwtTokenService.issue(user.getUsername(), user.getId(), roles, hospital.getId(),
                user.getFullName(), hospital.getName(), hospital.getCode(), null);

        return new RegisterHospitalResponse(toView(hospital), user.getId(), user.getUsername(), token, "Bearer", jwtTokenService.ttlSeconds());
    }

    @Transactional(readOnly = true)
    public HospitalView current(Long unitId) {
        if (unitId == null) {
            throw new ResourceNotFoundException("IAM011", "Hospital not found");
        }
        Hospital h = hospitalRepository.findById(unitId)
                .orElseThrow(() -> new ResourceNotFoundException("IAM011", "Hospital not found: " + unitId));
        return toView(h);
    }

    @Transactional
    public HospitalView update(Long unitId, com.hims.iam.api.dto.HospitalDtos.UpdateHospitalRequest req) {
        if (unitId == null) {
            throw new ResourceNotFoundException("IAM011", "Hospital not found");
        }
        Hospital h = hospitalRepository.findById(unitId)
                .orElseThrow(() -> new ResourceNotFoundException("IAM011", "Hospital not found: " + unitId));
        if (req.name() != null) h.setName(req.name());
        if (req.hospitalType() != null) h.setHospitalType(req.hospitalType());
        if (req.bedCapacity() != null) h.setBedCapacity(req.bedCapacity());
        // Country first: the three checks below use the new country, or the stored one when none is sent.
        if (req.country() != null) h.setCountry(CountryRules.requireListed(req.country()));
        if (req.registrationNo() != null) h.setRegistrationNo(CountryRules.normalize(h.getCountry(), "registrationNo", req.registrationNo()));
        if (req.addressLine1() != null) h.setAddressLine1(req.addressLine1());
        if (req.city() != null) h.setCity(req.city());
        if (req.state() != null) h.setState(req.state());
        if (req.pincode() != null) h.setPincode(CountryRules.normalize(h.getCountry(), "pincode", req.pincode()));
        if (req.contactNo() != null) h.setContactNo(CountryRules.normalize(h.getCountry(), "contactNo", req.contactNo()));
        if (req.email() != null) h.setEmail(req.email());
        h.setUpdatedDatetime(Timestamp.from(Instant.now()));
        hospitalRepository.save(h);
        return toView(h);
    }

    @Transactional
    public HospitalView onboarding(Long unitId, Integer step, Boolean completed) {
        if (unitId == null) {
            throw new ResourceNotFoundException("IAM011", "Hospital not found");
        }
        Hospital h = hospitalRepository.findById(unitId)
                .orElseThrow(() -> new ResourceNotFoundException("IAM011", "Hospital not found: " + unitId));
        if (step != null) h.setOnboardingStep(step);
        if (Boolean.TRUE.equals(completed)) {
            h.setOnboardingStatus("COMPLETED");
        } else {
            h.setOnboardingStatus("IN_PROGRESS");
        }
        h.setUpdatedDatetime(Timestamp.from(Instant.now()));
        hospitalRepository.save(h);
        return toView(h);
    }

    @Transactional(readOnly = true)
    public PlatformSummary summary() {
        long total = hospitalRepository.count();
        long active = hospitalRepository.countByLifecycleStatus("ACTIVE");
        long suspended = hospitalRepository.countByLifecycleStatus("SUSPENDED");
        long completed = hospitalRepository.countByOnboardingStatus("COMPLETED");
        long pending = total - completed;
        long totalUsers = userRepository.count();
        Instant cutoff = Instant.now().minusSeconds(30L * 24 * 3600);
        Timestamp cutoffTs = Timestamp.from(cutoff);
        long last30 = hospitalRepository.findAll().stream()
                .filter(h -> h.getAddedDatetime() != null && h.getAddedDatetime().toInstant().isAfter(cutoff))
                .count();
        return new PlatformSummary(total, active, suspended, completed, pending, totalUsers, last30);
    }

    @Transactional(readOnly = true)
    public List<PlatformHospitalRow> list(String search, String lifecycleStatus) {
        List<Hospital> all = hospitalRepository.findByOrderByIdDesc();
        return all.stream()
                .filter(h -> {
                    if (lifecycleStatus != null && !lifecycleStatus.isBlank() && !lifecycleStatus.equalsIgnoreCase(h.getLifecycleStatus())) return false;
                    if (search != null && !search.isBlank()) {
                        String s = search.toLowerCase(Locale.ROOT);
                        return (h.getCode() != null && h.getCode().toLowerCase(Locale.ROOT).contains(s))
                                || (h.getName() != null && h.getName().toLowerCase(Locale.ROOT).contains(s));
                    }
                    return true;
                })
                .map(this::toRow)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlatformHospitalRow getPlatformHospital(Long id) {
        Hospital h = hospitalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("IAM011", "Hospital not found: " + id));
        return toRow(h);
    }

    @Transactional
    public PlatformHospitalRow createPlatformHospital(RegisterHospitalRequest request) {
        RegisterHospitalResponse resp = register(request);
        Hospital h = hospitalRepository.findById(resp.hospital().id()).orElseThrow();
        return toRow(h);
    }

    @Transactional
    public PlatformHospitalRow updateStatus(Long id, String lifecycleStatus) {
        String upper = lifecycleStatus == null ? null : lifecycleStatus.toUpperCase(Locale.ROOT);
        if (!"ACTIVE".equals(upper) && !"SUSPENDED".equals(upper)) {
            throw new InvalidRequestException("IAM003", "lifecycleStatus must be ACTIVE or SUSPENDED");
        }
        Hospital h = hospitalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("IAM011", "Hospital not found: " + id));
        h.setLifecycleStatus(upper);
        h.setUpdatedDatetime(Timestamp.from(Instant.now()));
        hospitalRepository.save(h);
        return toRow(h);
    }

    @Transactional(readOnly = true)
    public LoginResponse access(Long hospitalId, String superAdminUsername, Long superAdminUserId, List<String> superAdminRoles, String superAdminFullName) {
        Hospital h = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("IAM011", "Hospital not found: " + hospitalId));
        if ("SUSPENDED".equalsIgnoreCase(h.getLifecycleStatus())) {
            throw new InvalidRequestException("IAM012", "Hospital is suspended");
        }
        String token = jwtTokenService.issue(superAdminUsername, superAdminUserId, superAdminRoles, h.getId(),
                superAdminFullName, h.getName(), h.getCode(), superAdminUsername);
        boolean onboardingCompleted = "COMPLETED".equalsIgnoreCase(h.getOnboardingStatus());
        return new LoginResponse(token, "Bearer", jwtTokenService.ttlSeconds(),
                superAdminUserId, superAdminUsername, superAdminRoles,
                superAdminFullName, h.getId(), h.getName(), h.getCode(), onboardingCompleted);
    }

    private PlatformHospitalRow toRow(Hospital h) {
        long userCount = 0;
        try {
            userCount = userRepository.countByUnitId(h.getId());
        } catch (Exception ignored) {}
        String adminUsername = null;
        try {
            Optional<UserRoleMaster> adminRole = roleMasterRepository.findByCodeIgnoreCase("admin");
            if (adminRole.isPresent()) {
                Optional<UserRole> grant = userRoleRepository.findFirstByUnitIdAndRoleIdAndStatusTrueOrderByIdAsc(h.getId(), adminRole.get().getId());
                if (grant.isPresent()) {
                    Optional<UserDetail> user = userRepository.findById(grant.get().getUserId());
                    if (user.isPresent() && Boolean.TRUE.equals(user.get().getStatus())) {
                        adminUsername = user.get().getUsername();
                    }
                }
                if (adminUsername == null) {
                    Optional<UserDetail> fallback = userRepository.findFirstByUnitIdAndStatusTrueOrderByIdAsc(h.getId());
                    if (fallback.isPresent()) {
                        // verify admin role for fallback? just return first user that is admin
                        List<UserRole> grants = userRoleRepository.findByUserIdAndStatusTrue(fallback.get().getId());
                        boolean isAdmin = grants.stream().anyMatch(g -> g.getRoleId().equals(adminRole.get().getId()));
                        if (isAdmin) adminUsername = fallback.get().getUsername();
                    }
                }
            }
        } catch (Exception ignored) {}
        Instant createdAt = h.getAddedDatetime() != null ? h.getAddedDatetime().toInstant() : null;
        return new PlatformHospitalRow(h.getId(), h.getCode(), h.getName(), h.getHospitalType(), h.getBedCapacity(),
                h.getRegistrationNo(), h.getAddressLine1(), h.getCity(), h.getState(), h.getCountry(), h.getPincode(),
                h.getContactNo(), h.getEmail(), h.getLifecycleStatus(), h.getOnboardingStatus(), h.getOnboardingStep(),
                createdAt, userCount, adminUsername);
    }

    private HospitalView toView(Hospital h) {
        Instant createdAt = h.getAddedDatetime() != null ? h.getAddedDatetime().toInstant() : null;
        return new HospitalView(h.getId(), h.getCode(), h.getName(), h.getHospitalType(), h.getBedCapacity(),
                h.getRegistrationNo(), h.getAddressLine1(), h.getCity(), h.getState(), h.getCountry(), h.getPincode(),
                h.getContactNo(), h.getEmail(), h.getLifecycleStatus(), h.getOnboardingStatus(), h.getOnboardingStep(),
                createdAt);
    }

    private String generateCode(String name) {
        if (name == null || name.isBlank()) return "HOSP";
        String upper = name.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (upper.length() < 3) {
            upper = (upper + "HOSP").substring(0, 3);
        }
        if (upper.length() > 32) upper = upper.substring(0, 32);
        // ensure at least 3 chars
        return upper;
    }
}
