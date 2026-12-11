package com.workpulse.service;
import com.workpulse.domain.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.util.StringUtils; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.UserRepository;
import com.workpulse.security.*; import com.workpulse.util.LoginRateLimiter; import lombok.RequiredArgsConstructor; import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
@Service @RequiredArgsConstructor
public class AuthService {
  private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt; private final AuditService audit; private final LoginRateLimiter limiter;
  // noRollbackFor: the LOGIN_FAILED audit row must survive the 401 exception
  @Transactional(noRollbackFor = ApiException.class)
  public LoginResponse login(LoginRequest req) {
    String key = req.email().trim().toLowerCase(); limiter.check(key);
    User u = users.findByEmailIgnoreCase(key).orElse(null);
    if (u == null || !encoder.matches(req.password(), u.getPassword())) {   // same message for both cases: no account enumeration
      limiter.failed(key); if (u != null) audit.log(u.getId(), "LOGIN_FAILED", "USER", u.getId(), null);
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"); }
    if (!u.isActive()) throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Please contact your admin.");
    limiter.reset(key); audit.log(u.getId(), "LOGIN", "USER", u.getId(), null);
    return new LoginResponse(jwt.generate(u), UserInfo.from(u)); }
  @Value("${app.signup.enabled:true}") private boolean signupEnabled;
  @Value("${app.signup.allowed-domain:}") private String allowedDomain;
  /** Self sign-up. Role is ALWAYS EMPLOYEE (never taken from the client); admins are created only by seed/existing admins. */
  @Transactional
  public UserInfo register(RegisterRequest r) {
    if (!signupEnabled) throw ApiException.forbidden("Sign up is currently disabled. Please ask an admin to create your account.");
    String email = r.email().trim().toLowerCase();
    if (StringUtils.hasText(allowedDomain) && !email.endsWith("@" + allowedDomain.trim().toLowerCase())) throw ApiException.badRequest("Sign up is allowed only with an @" + allowedDomain.trim() + " email address.");
    if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("An account with this email already exists. Please sign in.");
    User u = users.save(User.builder().name(r.name().trim()).email(email).password(encoder.encode(r.password())).role(Role.EMPLOYEE).active(true).build());   // concurrent duplicate => DB unique => 409
    audit.log(u.getId(), "USER_REGISTERED", "USER", u.getId(), "email=" + email);
    return UserInfo.from(u); }
  @Transactional(readOnly = true)
  public UserInfo profile(AuthUser me) { return UserInfo.from(users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"))); }
  @Transactional(noRollbackFor = ApiException.class)
  public void changePassword(AuthUser me, ChangePasswordRequest req) {
    User u = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
    if (!encoder.matches(req.currentPassword(), u.getPassword())) throw ApiException.badRequest("Current password is incorrect");
    u.setPassword(encoder.encode(req.newPassword())); audit.log(u.getId(), "PASSWORD_CHANGED", "USER", u.getId(), null); }
}
