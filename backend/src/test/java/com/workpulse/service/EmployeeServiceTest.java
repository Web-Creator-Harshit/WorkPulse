package com.workpulse.service;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.ArgumentMatchers.*; import static org.mockito.Mockito.*;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser;
import org.junit.jupiter.api.*; import org.junit.jupiter.api.extension.ExtendWith; import org.mockito.*; import org.mockito.junit.jupiter.*; import org.mockito.quality.Strictness; import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder; import java.util.*;
@ExtendWith(MockitoExtension.class) @MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeServiceTest {
  @Mock UserRepository users; @Mock DepartmentRepository departments; @Mock PasswordEncoder encoder; @Mock AuditService audit;
  EmployeeService svc; AuthUser admin = new AuthUser(9L, "admin@x.com", Role.ADMIN);
  @BeforeEach void setUp() { svc = new EmployeeService(users, departments, encoder, audit); }
  @Test void create_hashesPassword_defaultsRole_andAudits() {
    when(encoder.encode("Pass@1234")).thenReturn("HASH"); when(users.save(any(User.class))).thenAnswer(i -> { User u = i.getArgument(0); u.setId(10L); return u; });
    svc.create(admin, new EmployeeRequest("Riya", "Riya@X.com", null, null, "Pass@1234"));
    ArgumentCaptor<User> c = ArgumentCaptor.forClass(User.class); verify(users).save(c.capture());
    assertEquals("HASH", c.getValue().getPassword()); assertEquals(Role.EMPLOYEE, c.getValue().getRole()); assertEquals("riya@x.com", c.getValue().getEmail());
    verify(audit).log(eq(9L), eq("EMPLOYEE_CREATED"), eq("USER"), eq(10L), anyString()); }
  @Test void create_duplicateEmail_is409() { when(users.existsByEmailIgnoreCase("a@x.com")).thenReturn(true);
    assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> svc.create(admin, new EmployeeRequest("A", "a@x.com", null, null, "Pass@1234"))).getStatus()); }
  @Test void create_withoutPassword_is400() { assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, () -> svc.create(admin, new EmployeeRequest("A", "a@x.com", null, null, null))).getStatus()); }
  @Test void deactivate_ownAccount_isBlocked() { assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, () -> svc.setActive(admin, 9L, false)).getStatus()); verifyNoInteractions(users); }
  @Test void deactivate_setsInactive_neverDeletes() { User u = User.builder().id(3L).name("B").email("b@x.com").role(Role.EMPLOYEE).build(); when(users.findById(3L)).thenReturn(Optional.of(u));
    svc.setActive(admin, 3L, false); assertFalse(u.isActive()); verify(users, never()).delete(any(User.class)); verify(audit).log(eq(9L), eq("EMPLOYEE_DEACTIVATED"), eq("USER"), eq(3L), isNull()); }
  @Test void resetPassword_withoutBody_generatesTemporaryPassword() { User u = User.builder().id(3L).name("B").email("b@x.com").role(Role.EMPLOYEE).build(); when(users.findById(3L)).thenReturn(Optional.of(u)); when(encoder.encode(anyString())).thenReturn("H");
    TemporaryPasswordResponse r = svc.resetPassword(admin, 3L, null); assertEquals(12, r.temporaryPassword().length()); assertEquals("H", u.getPassword()); }
  @Test void resetPassword_withBody_doesNotEchoPassword() { User u = User.builder().id(3L).name("B").email("b@x.com").role(Role.EMPLOYEE).build(); when(users.findById(3L)).thenReturn(Optional.of(u)); when(encoder.encode("NewPass@123")).thenReturn("H2");
    assertNull(svc.resetPassword(admin, 3L, new ResetPasswordRequest("NewPass@123")).temporaryPassword()); assertEquals("H2", u.getPassword()); }
}
