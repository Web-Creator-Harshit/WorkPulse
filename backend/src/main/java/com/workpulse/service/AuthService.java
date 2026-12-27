package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*;
import com.workpulse.security.*; import com.workpulse.util.LoginRateLimiter; import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.time.Instant;
@Service
public class AuthService {
  private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt; private final AuditService audit; private final LoginRateLimiter limiter; private final RegistrationRequestRepository signups;
  private final String dummyHash;   // compared against when the email is unknown so response time does not reveal whether an account exists
  public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, AuditService audit, LoginRateLimiter limiter, RegistrationRequestRepository signups) {
    this.users = users; this.encoder = encoder; this.jwt = jwt; this.audit = audit; this.limiter = limiter; this.signups = signups; this.dummyHash = encoder.encode("workpulse-timing-equaliser"); }
  // noRollbackFor: the LOGIN_FAILED audit row must survive the 401 exception
  @Transactional(noRollbackFor = ApiException.class)
  public LoginResponse login(LoginRequest req) {
    String key = req.email().trim().toLowerCase(); limiter.check(key);
    User u = users.findByEmailIgnoreCase(key).orElse(null);
    RegistrationRequest pending = u == null ? signups.findFirstByEmailIgnoreCaseOrderByIdDesc(key).orElse(null) : null;
    // exactly one BCrypt comparison on every path (existing user, sign-up request, or unknown email)
    boolean passwordOk = encoder.matches(req.password(), u != null ? u.getPassword() : pending != null ? pending.getPassword() : dummyHash);
    if (u == null && pending != null && passwordOk && pending.getStatus() != RegStatus.APPROVED) {   // only someone who proved the password learns the request status
      limiter.reset(key);
      throw new ApiException(HttpStatus.FORBIDDEN, pending.getStatus() == RegStatus.PENDING ? "Your sign-up request is awaiting admin approval. You can sign in once it is approved." : "Your sign-up request was not approved. Please contact your administrator."); }
    if (u == null || !passwordOk) {   // same message and same work for both cases: no account enumeration
      limiter.failed(key); if (u != null) audit.log(u.getId(), "LOGIN_FAILED", "USER", u.getId(), null);
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"); }
    if (!u.isActive()) { audit.log(u.getId(), "LOGIN_BLOCKED", "USER", u.getId(), "inactive account"); throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Please contact your admin."); }
    limiter.reset(key); audit.log(u.getId(), "LOGIN", "USER", u.getId(), null);
    return new LoginResponse(jwt.generate(u), UserInfo.from(u)); }
  /** Server-side logout: every token issued up to now stops working. */
  @Transactional
  public void logout(AuthUser me) { users.findById(me.id()).ifPresent(u -> { u.setTokensValidAfter(Instant.now()); audit.log(u.getId(), "LOGOUT", "USER", u.getId(), null); }); }
  @Transactional(readOnly = true)
  public UserInfo profile(AuthUser me) { return UserInfo.from(users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"))); }
  /** Changes the caller's own password (identity from the JWT), clears the forced-change flag, revokes old tokens and returns a fresh one. */
  @Transactional(noRollbackFor = ApiException.class)
  public LoginResponse changePassword(AuthUser me, ChangePasswordRequest req) {
    User u = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
    if (!encoder.matches(req.currentPassword(), u.getPassword())) { audit.log(u.getId(), "PASSWORD_CHANGE_FAILED", "USER", u.getId(), null); throw ApiException.badRequest("Current password is incorrect"); }
    if (req.currentPassword().equals(req.newPassword())) throw ApiException.badRequest("New password must be different from the current password");
    u.setPassword(encoder.encode(req.newPassword())); u.setMustChangePassword(false); u.setTokensValidAfter(Instant.now());
    audit.log(u.getId(), "PASSWORD_CHANGED", "USER", u.getId(), null);
    return new LoginResponse(jwt.generate(u), UserInfo.from(u)); }
}
