package com.workpulse.service;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.ArgumentMatchers.*; import static org.mockito.Mockito.*;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser;
import org.junit.jupiter.api.*; import org.junit.jupiter.api.extension.ExtendWith; import org.mockito.*; import org.mockito.junit.jupiter.*; import org.mockito.quality.Strictness; import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
@ExtendWith(MockitoExtension.class) @MockitoSettings(strictness = Strictness.LENIENT)
class SignupServiceTest {
  @Mock RegistrationRequestRepository requests; @Mock UserRepository users; @Mock DepartmentRepository departments; @Mock PasswordEncoder encoder; @Mock AuditService audit; SignupService svc; AuthUser admin = new AuthUser(1L, "admin@x.com", Role.ADMIN);
  @BeforeEach void setUp() {
    svc = new SignupService(requests, users, departments, encoder, audit); when(encoder.encode(anyString())).thenReturn("HASH");
    when(requests.save(any())).thenAnswer(i -> { RegistrationRequest x = i.getArgument(0); x.setId(3L); return x; }); when(users.save(any())).thenAnswer(i -> { User u = i.getArgument(0); u.setId(9L); return u; }); }
  private SignupRequest req(String email, String role) { return new SignupRequest("Riya Sharma", email, "Good@1234", role); }
  private RegistrationRequest pending() { return RegistrationRequest.builder().id(3L).name("Riya Sharma").email("riya@x.com").password("HASH").jobRole(JobRole.HR).build(); }
  @Test void request_newEmail_filesPendingRequest_andCreatesNoUser() {
    MessageResponse r = svc.request(req("Riya@X.com", "hr")); assertEquals(SignupService.ACK, r.message());
    ArgumentCaptor<RegistrationRequest> c = ArgumentCaptor.forClass(RegistrationRequest.class); verify(requests).save(c.capture());
    assertEquals(RegStatus.PENDING, c.getValue().getStatus()); assertEquals("riya@x.com", c.getValue().getEmail()); assertEquals(JobRole.HR, c.getValue().getJobRole()); assertEquals("HASH", c.getValue().getPassword()); verify(users, never()).save(any()); }
  @Test void request_existingAccountOrPendingRequest_isSilentlyIgnored_withSameMessage() {
    when(users.existsByEmailIgnoreCase("riya@x.com")).thenReturn(true); assertEquals(SignupService.ACK, svc.request(req("riya@x.com", "HR")).message()); verify(requests, never()).save(any());
    when(users.existsByEmailIgnoreCase("riya@x.com")).thenReturn(false); when(requests.existsByEmailIgnoreCaseAndStatus("riya@x.com", RegStatus.PENDING)).thenReturn(true); assertEquals(SignupService.ACK, svc.request(req("riya@x.com", "HR")).message()); verify(requests, never()).save(any()); }
  @Test void request_unknownJobRole_is400() { assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, () -> svc.request(req("a@x.com", "SUPER_ADMIN"))).getStatus()); verify(requests, never()).save(any()); }
  @Test void request_whenTooManyPending_is503() { when(requests.countByStatus(RegStatus.PENDING)).thenReturn(500L); assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertThrows(ApiException.class, () -> svc.request(req("a@x.com", "HR"))).getStatus()); }
  @Test void approve_createsEmployeeAccount_neverAdmin_withRequestersOwnPasswordHash() {
    when(requests.findById(3L)).thenReturn(Optional.of(pending())); svc.approve(admin, 3L, null);
    ArgumentCaptor<User> c = ArgumentCaptor.forClass(User.class); verify(users).save(c.capture()); User u = c.getValue();
    assertEquals(Role.EMPLOYEE, u.getRole()); assertEquals(JobRole.HR, u.getJobRole()); assertEquals("HASH", u.getPassword()); assertFalse(u.isMustChangePassword()); assertTrue(u.isActive());
    verify(audit).log(eq(1L), eq("SIGNUP_APPROVED"), eq("USER"), eq(9L), anyString()); }
  @Test void approve_marksRequestApproved() { RegistrationRequest x = pending(); when(requests.findById(3L)).thenReturn(Optional.of(x)); SignupRequestInfo info = svc.approve(admin, 3L, null); assertEquals("APPROVED", info.status()); assertEquals(1L, x.getReviewedBy()); }
  @Test void approve_alreadyReviewed_is409() { RegistrationRequest x = pending(); x.setStatus(RegStatus.REJECTED); when(requests.findById(3L)).thenReturn(Optional.of(x)); assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> svc.approve(admin, 3L, null)).getStatus()); verify(users, never()).save(any()); }
  @Test void approve_whenEmailBecameTaken_is409() { when(requests.findById(3L)).thenReturn(Optional.of(pending())); when(users.existsByEmailIgnoreCase("riya@x.com")).thenReturn(true); assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> svc.approve(admin, 3L, null)).getStatus()); }
  @Test void reject_setsStatus_keepsReason_andCreatesNoUser() { RegistrationRequest x = pending(); when(requests.findById(3L)).thenReturn(Optional.of(x)); SignupRequestInfo info = svc.reject(admin, 3L, "  Not part of the team "); assertEquals("REJECTED", info.status()); assertEquals("Not part of the team", x.getReviewReason()); verify(users, never()).save(any()); }
}
