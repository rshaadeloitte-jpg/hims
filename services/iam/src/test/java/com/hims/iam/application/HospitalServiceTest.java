package com.hims.iam.application;

import com.hims.iam.api.dto.AuthDtos.LoginResponse;
import com.hims.iam.api.dto.HospitalDtos.HospitalView;
import com.hims.iam.api.dto.HospitalDtos.PlatformHospitalRow;
import com.hims.iam.api.dto.HospitalDtos.RegisterHospitalRequest;
import com.hims.iam.api.dto.HospitalDtos.RegisterHospitalResponse;
import com.hims.iam.application.exceptions.InvalidRequestException;
import com.hims.iam.domain.model.Hospital;
import com.hims.iam.domain.model.UserDetail;
import com.hims.iam.domain.model.UserRoleMaster;
import com.hims.iam.domain.repository.HospitalRepository;
import com.hims.iam.domain.repository.UserDetailRepository;
import com.hims.iam.domain.repository.UserRoleMasterRepository;
import com.hims.iam.domain.repository.UserRoleRepository;
import com.hims.iam.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HospitalServiceTest {

    @Mock private HospitalRepository hospitalRepository;
    @Mock private UserDetailRepository userRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private UserRoleMasterRepository roleMasterRepository;
    @Mock private JwtTokenService jwtTokenService;
    @Mock private PasswordEncoder passwordEncoder;

    private HospitalService service;

    @BeforeEach
    void setUp() {
        service = new HospitalService(hospitalRepository, userRepository, userRoleRepository, roleMasterRepository, jwtTokenService, passwordEncoder);
        lenient().when(hospitalRepository.save(any(Hospital.class))).thenAnswer(i -> {
            Hospital h = i.getArgument(0);
            if (h.getId() == null) h.setId(1001L);
            if (h.getAddedDatetime() == null) h.setAddedDatetime(Timestamp.from(Instant.now()));
            return h;
        });
        lenient().when(userRepository.save(any(UserDetail.class))).thenAnswer(i -> {
            UserDetail u = i.getArgument(0);
            if (u.getId() == null) u.setId(55L);
            return u;
        });
        UserRoleMaster adminRole = new UserRoleMaster();
        adminRole.setId(1L);
        adminRole.setCode("admin");
        lenient().when(roleMasterRepository.findByCodeIgnoreCase("admin")).thenReturn(Optional.of(adminRole));
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("$2a$hashed");
        lenient().when(jwtTokenService.ttlSeconds()).thenReturn(1800L);
        lenient().when(jwtTokenService.issue(anyString(), anyLong(), any(), any(), any(), any(), any(), any())).thenReturn("jwt-token");
    }

    private RegisterHospitalRequest req(String code, String username) {
        return new RegisterHospitalRequest("City Care Hospital", code, "MULTI_SPECIALITY", 120, "REG123",
                "Addr1", "City", "State", "Country", "123456", "9999999999", "h@h.in",
                "Admin One", username, "StrongPass1", null);
    }

    @Test
    void register_happyPath_createsHospitalAndAdminAndIssuesToken() {
        when(hospitalRepository.findByCodeIgnoreCase("CITYCARE")).thenReturn(Optional.empty());
        when(userRepository.findByUsernameIgnoreCase("admin1")).thenReturn(Optional.empty());

        RegisterHospitalResponse resp = service.register(req("CITYCARE", "admin1"));

        assertThat(resp.hospital().code()).isEqualTo("CITYCARE");
        assertThat(resp.adminUsername()).isEqualTo("admin1");
        assertThat(resp.accessToken()).isEqualTo("jwt-token");
        verify(hospitalRepository).save(any(Hospital.class));
        verify(userRepository).save(any(UserDetail.class));
        verify(userRoleRepository).save(any());
    }

    @Test
    void register_duplicateCode_throwsIAM010() {
        Hospital existing = new Hospital();
        existing.setCode("CITYCARE");
        when(hospitalRepository.findByCodeIgnoreCase("CITYCARE")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.register(req("CITYCARE", "admin1")))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getErrorCode()).isEqualTo("IAM010"));
    }

    @Test
    void register_duplicateUsername_throwsIAM005() {
        when(hospitalRepository.findByCodeIgnoreCase("CITYCARE")).thenReturn(Optional.empty());
        when(userRepository.findByUsernameIgnoreCase("admin1")).thenReturn(Optional.of(new UserDetail()));

        assertThatThrownBy(() -> service.register(req("CITYCARE", "admin1")))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getErrorCode()).isEqualTo("IAM005"));
    }

    @Test
    void register_blankCode_generatesFromName() {
        when(hospitalRepository.findByCodeIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsernameIgnoreCase(anyString())).thenReturn(Optional.empty());

        RegisterHospitalRequest r = new RegisterHospitalRequest("City Care Hospital", null, null, null, null,
                null, null, null, null, null, "9999", "h@h.in", "Admin", "admin2", "StrongPass1", null);
        RegisterHospitalResponse resp = service.register(r);
        assertThat(resp.hospital().code()).isNotBlank();
        // generated code should be upper-case and derived from name
        assertThat(resp.hospital().code()).isEqualTo(resp.hospital().code().toUpperCase());
        ArgumentCaptor<Hospital> cap = ArgumentCaptor.forClass(Hospital.class);
        verify(hospitalRepository).save(cap.capture());
        assertThat(cap.getValue().getCode()).isEqualTo(cap.getValue().getCode().toUpperCase());
    }

    @Test
    void register_codeStoredUpperCase() {
        when(hospitalRepository.findByCodeIgnoreCase("CITYCARE")).thenReturn(Optional.empty());
        when(userRepository.findByUsernameIgnoreCase(anyString())).thenReturn(Optional.empty());
        RegisterHospitalRequest r = req("citycare", "admin3");
        RegisterHospitalResponse resp = service.register(r);
        assertThat(resp.hospital().code()).isEqualTo("CITYCARE");
    }

    @Test
    void onboarding_step_setsInProgress() {
        Hospital h = new Hospital();
        h.setId(1001L);
        h.setCode("C1");
        h.setName("H1");
        h.setOnboardingStatus("PENDING");
        h.setOnboardingStep(0);
        h.setLifecycleStatus("ACTIVE");
        h.setAddedDatetime(Timestamp.from(Instant.now()));
        when(hospitalRepository.findById(1001L)).thenReturn(Optional.of(h));
        when(hospitalRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        HospitalView v = service.onboarding(1001L, 2, false);
        assertThat(v.onboardingStep()).isEqualTo(2);
        assertThat(v.onboardingStatus()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void onboarding_completed_setsCompleted() {
        Hospital h = new Hospital();
        h.setId(1001L);
        h.setCode("C1");
        h.setName("H1");
        h.setOnboardingStatus("PENDING");
        h.setOnboardingStep(0);
        h.setLifecycleStatus("ACTIVE");
        h.setAddedDatetime(Timestamp.from(Instant.now()));
        when(hospitalRepository.findById(1001L)).thenReturn(Optional.of(h));
        when(hospitalRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        HospitalView v = service.onboarding(1001L, 5, true);
        assertThat(v.onboardingStatus()).isEqualTo("COMPLETED");
        assertThat(v.onboardingStep()).isEqualTo(5);
    }

    @Test
    void access_suspendedHospital_throwsIAM012() {
        Hospital h = new Hospital();
        h.setId(1001L);
        h.setCode("C1");
        h.setName("H1");
        h.setLifecycleStatus("SUSPENDED");
        h.setOnboardingStatus("COMPLETED");
        when(hospitalRepository.findById(1001L)).thenReturn(Optional.of(h));

        assertThatThrownBy(() -> service.access(1001L, "superadmin", 1L, List.of("superadmin"), "Super"))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getErrorCode()).isEqualTo("IAM012"));
    }

    @Test
    void access_activeHospital_returnsLoginResponseWithAct() {
        Hospital h = new Hospital();
        h.setId(1001L);
        h.setCode("C1");
        h.setName("City");
        h.setLifecycleStatus("ACTIVE");
        h.setOnboardingStatus("COMPLETED");
        when(hospitalRepository.findById(1001L)).thenReturn(Optional.of(h));
        when(jwtTokenService.issue(anyString(), anyLong(), any(), any(), any(), any(), any(), any())).thenReturn("act-token");
        when(jwtTokenService.ttlSeconds()).thenReturn(1800L);

        LoginResponse resp = service.access(1001L, "superadmin", 1L, List.of("superadmin"), "Super");
        assertThat(resp.accessToken()).isEqualTo("act-token");
        verify(jwtTokenService).issue(eq("superadmin"), eq(1L), eq(List.of("superadmin")), eq(1001L), eq("Super"), eq("City"), eq("C1"), eq("superadmin"));
    }
}
