package com.workpulse.service;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.ArgumentMatchers.*; import static org.mockito.Mockito.*;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser; import com.workpulse.security.JwtService; import com.workpulse.util.LoginRateLimiter;
import org.junit.jupiter.api.*; import org.junit.jupiter.api.extension.ExtendWith; import org.mockito.*; import org.mockito.junit.jupiter.*; import org.mockito.quality.Strictness; import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
@ExtendWith(MockitoExtension.class) @MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {
  @Mock UserRepository users; @Mock PasswordEncoder encoder; @Mock JwtService jwt; @Mock AuditService audit; @Mock LoginRateLimiter limiter; @Mock RegistrationRequestRepository signups; AuthService svc; User u; AuthUser me;
  @BeforeEach void setUp() {
    svc = new AuthService(users, encoder, jwt, audit, limiter, signups);
    u = User.builder().id(5L).name("Riya").email("riya@x.com").password("HASH").role(Role.EMPLOYEE).active(true).build(); me = new AuthUser(5L, "riya@x.com", Role.EMPLOYEE);
    when(users.findByEmailIgnoreCase("riya@x.com")).thenReturn(Optional.of(u)); when(users.findById(5L)).thenReturn(Optional.of(u)); when(jwt.generate(any())).thenReturn("TOKEN"); }
  @Test void login_wrongPassword_is401_sameMessageAsUnknownEmail_andCounted() {
    when(encoder.matches("bad", "HASH")).thenReturn(false);
    ApiException wrong = assertThrows(ApiException.class, () -> svc.login(new LoginRequest("riya@x.com", "bad")));
    ApiException unknown = assertThrows(ApiException.class, () -> svc.login(new LoginRequest("nobody@x.com", "bad")));
    assertEquals(HttpStatus.UNAUTHORIZED, wrong.getStatus()); assertEquals(wrong.getMessage(), unknown.getMessage());   // no account enumeration
    verify(limiter).failed("riya@x.com"); verify(limiter).failed("nobody@x.com"); verify(audit).log(eq(5L), eq("LOGIN_FAILED"), eq("USER"), eq(5L), isNull()); }
  @Test void login_pendingSignup_withCorrectPassword_is403_awaitingApproval() {
    RegistrationRequest rr = RegistrationRequest.builder().email("new@x.com").password("RHASH").jobRole(JobRole.HR).status(RegStatus.PENDING).build();
    when(signups.findFirstByEmailIgnoreCaseOrderByIdDesc("new@x.com")).thenReturn(Optional.of(rr)); when(encoder.matches("Good@123", "RHASH")).thenReturn(true);
    ApiException ex = assertThrows(ApiException.class, () -> svc.login(new LoginRequest("new@x.com", "Good@123")));
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatus()); assertTrue(ex.getMessage().contains("awaiting admin approval")); verify(jwt, never()).generate(any()); }
  @Test void login_pendingSignup_withWrongPassword_staysGeneric401() {
    RegistrationRequest rr = RegistrationRequest.builder().email("new@x.com").password("RHASH").jobRole(JobRole.HR).status(RegStatus.PENDING).build();
    when(signups.findFirstByEmailIgnoreCaseOrderByIdDesc("new@x.com")).thenReturn(Optional.of(rr)); when(encoder.matches("bad", "RHASH")).thenReturn(false);
    ApiException ex = assertThrows(ApiException.class, () -> svc.login(new LoginRequest("new@x.com", "bad"))); assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus()); assertEquals("Invalid email or password", ex.getMessage()); }
  @Test void login_success_returnsToken_resetsLimiter_andAudits() {
    when(encoder.matches("Good@123", "HASH")).thenReturn(true);
    LoginResponse r = svc.login(new LoginRequest("Riya@X.com", "Good@123")); assertEquals("TOKEN", r.token()); verify(limiter).reset("riya@x.com"); verify(audit).log(eq(5L), eq("LOGIN"), eq("USER"), eq(5L), isNull()); }
  @Test void login_blockedByRateLimiter_neverChecksPassword() {
    doThrow(new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many")).when(limiter).check("riya@x.com");
    assertEquals(HttpStatus.TOO_MANY_REQUESTS, assertThrows(ApiException.class, () -> svc.login(new LoginRequest("riya@x.com", "x"))).getStatus()); verify(encoder, never()).matches(eq("x"), eq("HASH")); }
  @Test void login_inactiveAccount_is403_afterCorrectPassword() {
    u.setActive(false); when(encoder.matches("Good@123", "HASH")).thenReturn(true);
    assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class, () -> svc.login(new LoginRequest("riya@x.com", "Good@123"))).getStatus()); verify(jwt, never()).generate(any()); }
  @Test void logout_revokesExistingTokens() { assertNull(u.getTokensValidAfter()); svc.logout(me); assertNotNull(u.getTokensValidAfter()); verify(audit).log(eq(5L), eq("LOGOUT"), eq("USER"), eq(5L), isNull()); }
  @Test void changePassword_wrongCurrent_is400_andDoesNotChange() {
    when(encoder.matches("wrong", "HASH")).thenReturn(false);
    assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, () -> svc.changePassword(me, new ChangePasswordRequest("wrong", "NewPass@123"))).getStatus()); assertEquals("HASH", u.getPassword()); }
  @Test void changePassword_success_clearsForcedFlag_revokesOldTokens_andReturnsNewToken() {
    u.setMustChangePassword(true); when(encoder.matches("Old@1234", "HASH")).thenReturn(true); when(encoder.encode("NewPass@123")).thenReturn("NEWHASH");
    LoginResponse r = svc.changePassword(me, new ChangePasswordRequest("Old@1234", "NewPass@123"));
    assertEquals("NEWHASH", u.getPassword()); assertFalse(u.isMustChangePassword()); assertNotNull(u.getTokensValidAfter()); assertEquals("TOKEN", r.token()); verify(audit).log(eq(5L), eq("PASSWORD_CHANGED"), eq("USER"), eq(5L), isNull()); }
  @Test void changePassword_sameAsCurrent_is400() {
    when(encoder.matches("Same@1234", "HASH")).thenReturn(true);
    assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, () -> svc.changePassword(me, new ChangePasswordRequest("Same@1234", "Same@1234"))).getStatus()); }
}
