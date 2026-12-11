package com.hims.iam.application;

import com.hims.iam.api.dto.UserDtos.AssignRolesRequest;
import com.hims.iam.api.dto.UserDtos.CreateUserRequest;
import com.hims.iam.api.dto.UserDtos.UpdateUserRequest;
import com.hims.iam.api.dto.UserDtos.UserView;
import com.hims.iam.application.exceptions.InvalidRequestException;
import com.hims.iam.application.exceptions.ResourceNotFoundException;
import com.hims.iam.domain.model.UserDetail;
import com.hims.iam.domain.model.UserRoleMaster;
import com.hims.iam.domain.repository.UserDetailRepository;
import com.hims.iam.domain.repository.UserRoleMasterRepository;
import com.hims.iam.domain.repository.UserRoleRepository;
import com.hims.iam.security.AuthContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTenantTest {

    @Mock private UserDetailRepository userRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private UserRoleMasterRepository roleMasterRepository;
    @Mock private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, userRoleRepository, roleMasterRepository, passwordEncoder);
        lenient().when(roleMasterRepository.findById(any())).thenAnswer(i -> {
            Long id = i.getArgument(0);
            UserRoleMaster rm = new UserRoleMaster();
            rm.setId(id);
            if (id.equals(1L)) rm.setCode("admin");
            else if (id.equals(99L)) rm.setCode("superadmin");
            else rm.setCode("staff");
            return Optional.of(rm);
        });
        lenient().when(roleMasterRepository.findByCodeIgnoreCase(anyString())).thenAnswer(i -> {
            String code = i.getArgument(0);
            UserRoleMaster rm = new UserRoleMaster();
            rm.setId("superadmin".equalsIgnoreCase(code) ? 99L : 1L);
            rm.setCode(code.toLowerCase());
            return Optional.of(rm);
        });
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setAuth(String username, List<String> roles, Long unitId) {
        List<SimpleGrantedAuthority> authorities = roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase())).toList();
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(username, null, authorities);
        auth.setDetails(new AuthContext(10L, unitId));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void get_otherUnit_throwsIAM006() {
        setAuth("admin1001", List.of("admin"), 1001L);
        UserDetail other = new UserDetail();
        other.setId(2L);
        other.setUnitId(1002L);
        other.setUsername("other");
        other.setStatus(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> userService.get(2L))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(e -> assertThat(((ResourceNotFoundException) e).getErrorCode()).isEqualTo("IAM006"));
    }

    @Test
    void update_otherUnit_throwsIAM006() {
        setAuth("admin1001", List.of("admin"), 1001L);
        UserDetail other = new UserDetail();
        other.setId(2L);
        other.setUnitId(1002L);
        other.setUsername("other");
        other.setStatus(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> userService.update(2L, new UpdateUserRequest(null, null, null, null, null, null, null, true)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void list_isConfinedToCallerUnit() {
        setAuth("admin1001", List.of("admin"), 1001L);
        UserDetail u1 = new UserDetail(); u1.setId(1L); u1.setUnitId(1001L); u1.setStatus(true); u1.setUsername("u1");
        UserDetail u2 = new UserDetail(); u2.setId(2L); u2.setUnitId(1002L); u2.setStatus(true); u2.setUsername("u2");
        when(userRepository.findByStatusTrueAndUnitIdOrderByIdAsc(1001L)).thenReturn(List.of(u1));
        when(userRoleRepository.findByUserIdAndStatusTrue(anyLong())).thenReturn(List.of());

        List<UserView> list = userService.list(1002L, null);
        // should ignore 1002 param and return only 1001
        assertThat(list).hasSize(1);
        assertThat(list.get(0).unitId()).isEqualTo(1001L);
        verify(userRepository).findByStatusTrueAndUnitIdOrderByIdAsc(1001L);
        verify(userRepository, never()).findByStatusTrueOrderByIdAsc();
    }

    @Test
    void create_forcesUnitToCaller() {
        setAuth("admin1001", List.of("admin"), 1001L);
        when(userRepository.findByUsernameIgnoreCase("newuser")).thenReturn(Optional.empty());
        when(userRepository.save(any(UserDetail.class))).thenAnswer(i -> {
            UserDetail u = i.getArgument(0);
            u.setId(99L);
            return u;
        });
        when(userRoleRepository.findByUserIdAndStatusTrue(anyLong())).thenReturn(List.of());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        CreateUserRequest req = new CreateUserRequest("newuser", "StrongPass1", "a@b.in", "A", null, 1002L, List.of(1L));
        UserView v = userService.create(req);
        assertThat(v.unitId()).isEqualTo(1001L);
    }

    @Test
    void assignRoles_superadmin_throwsIAM013() {
        setAuth("admin1001", List.of("admin"), 1001L);
        UserDetail target = new UserDetail(); target.setId(5L); target.setUnitId(1001L); target.setUsername("u"); target.setStatus(true);
        when(userRepository.findById(5L)).thenReturn(Optional.of(target));
        when(userRoleRepository.findByUserIdAndStatusTrue(5L)).thenReturn(List.of());

        assertThatThrownBy(() -> userService.assignRoles(5L, new AssignRolesRequest(List.of(99L))))
                .isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).getErrorCode()).isEqualTo("IAM013"));
    }

    @Test
    void superadmin_canAccessOtherUnit() {
        setAuth("super", List.of("superadmin"), null);
        UserDetail other = new UserDetail(); other.setId(2L); other.setUnitId(1002L); other.setUsername("other"); other.setStatus(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(other));
        when(userRoleRepository.findByUserIdAndStatusTrue(2L)).thenReturn(List.of());
        UserView v = userService.get(2L);
        assertThat(v.id()).isEqualTo(2L);
    }

    @Test
    void assignRoles_otherUnit_throwsIAM006() {
        setAuth("admin1001", List.of("admin"), 1001L);
        UserDetail other = new UserDetail(); other.setId(2L); other.setUnitId(1002L); other.setUsername("other"); other.setStatus(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> userService.assignRoles(2L, new AssignRolesRequest(List.of(1L))))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
