package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser; import com.workpulse.util.PageUtil;
import jakarta.persistence.criteria.Predicate; import lombok.RequiredArgsConstructor; import org.springframework.data.domain.*; import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils; import java.security.SecureRandom; import java.util.*;
@Service @RequiredArgsConstructor @Transactional
public class EmployeeService {
  private final UserRepository users; private final DepartmentRepository departments; private final PasswordEncoder encoder; private final AuditService audit;
  private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#";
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
    User u = users.save(User.builder().name(r.name().trim()).email(r.email().trim().toLowerCase()).password(encoder.encode(r.password()))
        .role(r.role() == null ? Role.EMPLOYEE : r.role()).department(dept(r.departmentId())).active(true).build());
    audit.log(admin.id(), "EMPLOYEE_CREATED", "USER", u.getId(), "email=" + u.getEmail() + ", role=" + u.getRole());
    return UserInfo.from(u); }
  public UserInfo update(AuthUser admin, Long id, EmployeeRequest r) {
    User u = find(id); String email = r.email().trim().toLowerCase();
    if (!u.getEmail().equalsIgnoreCase(email) && users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("An account with this email already exists");
    Role role = r.role() == null ? u.getRole() : r.role();
    if (u.getId().equals(admin.id()) && role != u.getRole()) throw ApiException.badRequest("You cannot change your own role");
    u.setName(r.name().trim()); u.setEmail(email); u.setRole(role); u.setDepartment(dept(r.departmentId()));
    audit.log(admin.id(), "EMPLOYEE_UPDATED", "USER", id, "email=" + email); return UserInfo.from(u); }
  public void setActive(AuthUser admin, Long id, boolean active) {
    if (!active && id.equals(admin.id())) throw ApiException.badRequest("You cannot deactivate your own account");
    User u = find(id); u.setActive(active);   // soft delete only: users are never hard-deleted
    audit.log(admin.id(), active ? "EMPLOYEE_ACTIVATED" : "EMPLOYEE_DEACTIVATED", "USER", id, null); }
  /** If admin supplies no password, a random temporary one is generated and returned ONCE. */
  public TemporaryPasswordResponse resetPassword(AuthUser admin, Long id, ResetPasswordRequest r) {
    User u = find(id); boolean generated = r == null || !StringUtils.hasText(r.newPassword());
    String pwd = generated ? randomPassword() : r.newPassword();
    u.setPassword(encoder.encode(pwd)); audit.log(admin.id(), "PASSWORD_RESET", "USER", id, null);
    return new TemporaryPasswordResponse(generated ? pwd : null); }
  private String randomPassword() { StringBuilder sb = new StringBuilder(); for (int i = 0; i < 12; i++) sb.append(ALPHABET.charAt(RNG.nextInt(ALPHABET.length()))); return sb.toString(); }
  private User find(Long id) { return users.findById(id).orElseThrow(() -> ApiException.notFound("Employee not found")); }
  private Department dept(Long id) { if (id == null) return null; return departments.findById(id).orElseThrow(() -> ApiException.badRequest("Department not found")); }
}
