package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser; import com.workpulse.util.*;
import lombok.RequiredArgsConstructor; import org.springframework.data.domain.*; import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.util.*; import java.util.stream.Collectors;
/** Self sign-up with approval: a public request never creates an account; an admin approves (account is created as EMPLOYEE) or rejects it. */
@Service @RequiredArgsConstructor @Transactional
public class SignupService {
  static final int MAX_PENDING = 500;   // flood guard
  static final String ACK = "Your sign-up request has been submitted. You will be able to sign in once an administrator approves it.";
  private final RegistrationRequestRepository requests; private final UserRepository users; private final DepartmentRepository departments; private final PasswordEncoder encoder; private final AuditService audit;
  /** Always answers with the same message (no account enumeration): an existing account or pending request is silently ignored. */
  public MessageResponse request(SignupRequest r) {
    JobRole role = parseRole(r.jobRole()); String email = r.email().trim().toLowerCase(); String hash = encoder.encode(r.password());   // hashed first: same work either way
    if (requests.countByStatus(RegStatus.PENDING) >= MAX_PENDING) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Sign-up is temporarily unavailable. Please contact your administrator.");
    String name = Sanitizer.line(r.name()); if (name == null || name.length() < 2) throw ApiException.badRequest("Please enter your full name");
    if (!users.existsByEmailIgnoreCase(email) && !requests.existsByEmailIgnoreCaseAndStatus(email, RegStatus.PENDING)) {
      RegistrationRequest x = requests.save(RegistrationRequest.builder().name(name).email(email).password(hash).jobRole(role).build());
      audit.log(null, "SIGNUP_REQUESTED", "SIGNUP_REQUEST", x.getId(), "email=" + email + ", jobRole=" + role.name()); }
    return new MessageResponse(ACK); }
  @Transactional(readOnly = true)
  public PageResponse<SignupRequestInfo> list(RegStatus status, int page, int size) {
    Pageable p = PageUtil.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")); Page<RegistrationRequest> pg = status == null ? requests.findAll(p) : requests.findByStatus(status, p);
    Set<Long> ids = pg.getContent().stream().map(RegistrationRequest::getReviewedBy).filter(Objects::nonNull).collect(Collectors.toSet());
    Map<Long, String> names = users.findAllById(ids).stream().collect(Collectors.toMap(User::getId, User::getName));
    return PageResponse.from(pg.map(x -> info(x, names))); }
  /** Creates the account. Permission is always EMPLOYEE (the requester cannot influence it); the job title is stored as a label. */
  public SignupRequestInfo approve(AuthUser admin, Long id, Long departmentId) {
    RegistrationRequest x = pending(id);
    if (users.existsByEmailIgnoreCase(x.getEmail())) throw ApiException.conflict("An account with this email already exists");
    Department d = departmentId == null ? null : departments.findById(departmentId).orElseThrow(() -> ApiException.badRequest("Department not found"));
    User u = users.save(User.builder().name(x.getName()).email(x.getEmail()).password(x.getPassword()).role(Role.EMPLOYEE).jobRole(x.getJobRole()).department(d).active(true).build());
    x.setStatus(RegStatus.APPROVED); x.setReviewedBy(admin.id()); x.setReviewedAt(Instant.now()); x.setReviewReason(null);
    audit.log(admin.id(), "SIGNUP_APPROVED", "USER", u.getId(), "email=" + u.getEmail() + ", jobRole=" + x.getJobRole().name());
    return info(x, Map.of()); }
  public SignupRequestInfo reject(AuthUser admin, Long id, String reason) {
    RegistrationRequest x = pending(id); x.setStatus(RegStatus.REJECTED); x.setReviewedBy(admin.id()); x.setReviewedAt(Instant.now()); x.setReviewReason(Sanitizer.optional(reason));
    audit.log(admin.id(), "SIGNUP_REJECTED", "SIGNUP_REQUEST", x.getId(), "email=" + x.getEmail());
    return info(x, Map.of()); }
  private RegistrationRequest pending(Long id) {
    RegistrationRequest x = requests.findById(id).orElseThrow(() -> ApiException.notFound("Sign-up request not found"));
    if (x.getStatus() != RegStatus.PENDING) throw ApiException.conflict("This request has already been reviewed"); return x; }
  private static JobRole parseRole(String code) {
    try { return JobRole.valueOf(code.trim().toUpperCase()); } catch (IllegalArgumentException e) { throw ApiException.badRequest("Please choose a valid job role"); } }
  private static SignupRequestInfo info(RegistrationRequest x, Map<Long, String> names) {
    return new SignupRequestInfo(x.getId(), x.getName(), x.getEmail(), x.getJobRole().name(), x.getJobRole().label(), x.getStatus().name(), x.getReviewReason(), x.getReviewedBy() == null ? null : names.get(x.getReviewedBy()), x.getCreatedAt(), x.getReviewedAt()); }
}
