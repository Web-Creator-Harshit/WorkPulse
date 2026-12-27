package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser; import com.workpulse.util.PageUtil;
import jakarta.persistence.criteria.Predicate; import lombok.RequiredArgsConstructor; import org.springframework.data.domain.*; import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils; import com.workpulse.util.Sanitizer; import java.security.SecureRandom; import java.time.Instant; import java.util.*;
@Service @RequiredArgsConstructor @Transactional
public class EmployeeService {
  private final UserRepository users; private final DepartmentRepository departments; private final PasswordEncoder encoder; private final AuditService audit;
  private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ", LOWER = "abcdefghijkmnopqrstuvwxyz", DIGITS = "23456789", ALPHABET = UPPER + LOWER + DIGITS + "@#";
  private static final SecureRandom RNG = new SecureRandom();
  @Transactional(readOnly = true)
  public PageResponse<UserInfo> list(String search, Long departmentId, Boolean active, int page, int size) {
    Specification<User> spec = (r, q, cb) -> {
      List<Predicate> p = new ArrayList<>();
      if (StringUtils.hasText(search)) { String like = "%" + search.trim().toLowerCase() + "%"; p.add(cb.or(cb.like(cb.lower(r.get("name")), like), cb.like(cb.lower(r.get("email")), like))); }
      if (departmentId != null) p.add(cb.equal(r.get("department").get("id"), departmentId));
      if (active != null) p.add(cb.equal(r.get("active"), active));
      return cb.and(p.toArray(new Predicate[0])); };
    return PageResponse.from(users.findAll(spec, PageUtil.of(page, size, Sort.by("name"))).map(UserInfo::from)); }
  public UserInfo create(AuthUser admin, EmployeeRequest r) {
    if (!StringUtils.hasText(r.password())) throw ApiException.badRequest("Password is required for a new employee");
    if (users.existsByEmailIgnoreCase(r.email().trim())) throw ApiException.conflict("An account with this email already exists");
    // role is only ever set here, by an admin (never by the account owner); the new user must choose their own password at first login
    User u = users.save(User.builder().name(Sanitizer.line(r.name())).email(r.email().trim().toLowerCase()).password(encoder.encode(r.password())).mustChangePassword(true)
        .role(r.role() == null ? Role.EMPLOYEE : r.role()).department(dept(r.departmentId())).active(true).build());
    audit.log(admin.id(), "EMPLOYEE_CREATED", "USER", u.getId(), "email=" + u.getEmail() + ", role=" + u.getRole());
    return UserInfo.from(u); }
  public UserInfo update(AuthUser admin, Long id, EmployeeRequest r) {
    User u = find(id); String email = r.email().trim().toLowerCase();
    if (!u.getEmail().equalsIgnoreCase(email) && users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("An account with this email already exists");
    Role role = r.role() == null ? u.getRole() : r.role();
    if (u.getId().equals(admin.id()) && role != u.getRole()) throw ApiException.badRequest("You cannot change your own role");
    String before = u.getRole().name(); u.setName(Sanitizer.line(r.name())); u.setEmail(email); u.setRole(role); u.setDepartment(dept(r.departmentId()));
    audit.log(admin.id(), "EMPLOYEE_UPDATED", "USER", id, "email=" + email + (before.equals(role.name()) ? "" : ", role " + before + " -> " + role)); return UserInfo.from(u); }
  public void setActive(AuthUser admin, Long id, boolean active) {
    if (!active && id.equals(admin.id())) throw ApiException.badRequest("You cannot deactivate your own account");
    User u = find(id); u.setActive(active); if (!active) u.setTokensValidAfter(Instant.now());   // soft delete only (users are never hard-deleted); deactivation revokes live tokens
    audit.log(admin.id(), active ? "EMPLOYEE_ACTIVATED" : "EMPLOYEE_DEACTIVATED", "USER", id, null); }
  /** If admin supplies no password, a random temporary one is generated and returned ONCE. */
  public TemporaryPasswordResponse resetPassword(AuthUser admin, Long id, ResetPasswordRequest r) {
    User u = find(id); boolean generated = r == null || !StringUtils.hasText(r.newPassword());
    String pwd = generated ? randomPassword() : r.newPassword();
    u.setPassword(encoder.encode(pwd)); u.setMustChangePassword(true); u.setTokensValidAfter(Instant.now());   // forces a new password at next login and ends existing sessions
    audit.log(admin.id(), "PASSWORD_RESET", "USER", id, generated ? "temporary password generated" : "password set by admin");
    return new TemporaryPasswordResponse(generated ? pwd : null); }
  /** 12 chars, always containing an upper-case letter, a lower-case letter and a digit so it satisfies the password policy. */
  private String randomPassword() {
    List<Character> c = new ArrayList<>(List.of(UPPER.charAt(RNG.nextInt(UPPER.length())), LOWER.charAt(RNG.nextInt(LOWER.length())), DIGITS.charAt(RNG.nextInt(DIGITS.length()))));
    while (c.size() < 12) c.add(ALPHABET.charAt(RNG.nextInt(ALPHABET.length())));
    Collections.shuffle(c, RNG); StringBuilder sb = new StringBuilder(); c.forEach(sb::append); return sb.toString(); }
  private User find(Long id) { return users.findById(id).orElseThrow(() -> ApiException.notFound("Employee not found")); }
  private Department dept(Long id) { if (id == null) return null; return departments.findById(id).orElseThrow(() -> ApiException.badRequest("Department not found")); }
}
