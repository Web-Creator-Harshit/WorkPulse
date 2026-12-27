package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser; import com.workpulse.util.PageUtil;
import jakarta.persistence.criteria.Predicate; import org.springframework.beans.factory.annotation.Value; import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*; import org.springframework.data.jpa.domain.Specification; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.workpulse.util.Sanitizer; import java.time.*; import java.util.*;
@Service @Transactional
public class DailyLogService {
  private static final String DUPLICATE = "Today's log has already been submitted. You can edit it until the deadline.";
  private final DailyLogRepository logs; private final UserRepository users; private final SettingService settings; private final AuditService audit; private final ZoneId zone;
  public DailyLogService(DailyLogRepository logs, UserRepository users, SettingService settings, AuditService audit, @Value("${app.timezone}") String tz) {
    this.logs = logs; this.users = users; this.settings = settings; this.audit = audit; this.zone = ZoneId.of(tz); }
  private LocalDate today() { return LocalDate.now(zone); }
  private boolean beforeDeadline() { return !LocalTime.now(zone).isAfter(settings.deadline()); }
  private LogResponse own(DailyLog l, boolean tasks) { return LogResponse.from(l, tasks, l.getLogDate().equals(today()) && beforeDeadline()); }

  // ---------------- Employee ----------------
  /** RULES #1 & #2: user comes from JWT, date is server-side "today", one log per (user, date). Deadline => ON_TIME / LATE. */
  public LogResponse submit(AuthUser me, LogRequest req) {
    User u = users.findById(me.id()).orElseThrow(() -> ApiException.notFound("User not found"));
    LocalDate today = today();
    Optional<DailyLog> existing = logs.findByUserIdAndLogDate(me.id(), today);
    if (existing.isPresent() && existing.get().isActive()) throw ApiException.conflict(DUPLICATE);
    boolean late = !beforeDeadline();
    if (late && !settings.allowLate()) throw ApiException.forbidden("The deadline has passed and late submission is not allowed. Please contact your admin.");
    // A soft-deleted log still occupies the UNIQUE slot, so re-submitting revives that row instead of inserting a second one.
    DailyLog log = existing.orElseGet(() -> DailyLog.builder().user(u).logDate(today).build());
    apply(log, req); log.setActive(true); log.setReviewStatus(ReviewStatus.PENDING); log.setReviewReason(null); log.setStatus(late ? LogStatus.LATE : LogStatus.ON_TIME); log.setSubmittedAt(Instant.now());
    try { log = logs.saveAndFlush(log); }
    catch (DataIntegrityViolationException e) { throw ApiException.conflict(DUPLICATE); }   // concurrent double-submit
    audit.log(me.id(), "LOG_SUBMITTED", "DAILY_LOG", log.getId(), "date=" + today + ", status=" + log.getStatus());
    return own(log, true); }
  /** FR-DL-004: employee may edit only today's log and only until the configured deadline. */
  public LogResponse editOwn(AuthUser me, Long id, LogRequest req) {
    DailyLog log = logs.findByIdAndUserId(id, me.id()).filter(DailyLog::isActive).orElseThrow(() -> ApiException.notFound("Log not found"));
    if (!log.getLogDate().equals(today()) || !beforeDeadline()) throw ApiException.forbidden("The deadline has passed; this log can no longer be edited (read-only). Please contact your admin.");
    apply(log, req); log.setReviewStatus(ReviewStatus.PENDING); log.setReviewReason(null);   // edited => needs re-review
    audit.log(me.id(), "LOG_EDITED", "DAILY_LOG", id, "by=employee"); return own(log, true); }
  @Transactional(readOnly = true)
  public LogResponse todayOwn(AuthUser me) {
    return logs.findByUserIdAndLogDate(me.id(), today()).filter(DailyLog::isActive).map(l -> own(l, true)).orElseThrow(() -> ApiException.notFound("No log submitted for today")); }
  @Transactional(readOnly = true)
  public PageResponse<LogResponse> history(AuthUser me, LocalDate from, LocalDate to, int page, int size) {
    boolean open = beforeDeadline(); LocalDate t = today();
    return PageResponse.from(logs.findAll(spec(me.id(), null, from, to, null), PageUtil.of(page, size, SORT)).map(l -> LogResponse.from(l, false, open && l.getLogDate().equals(t)))); }
  @Transactional(readOnly = true)
  public LogResponse getOwn(AuthUser me, Long id) {   // findByIdAndUserId => another employee's log id returns 404, never their data
    return logs.findByIdAndUserId(id, me.id()).filter(DailyLog::isActive).map(l -> own(l, true)).orElseThrow(() -> ApiException.notFound("Log not found")); }

  // ---------------- Admin ----------------
  @Transactional(readOnly = true)
  public PageResponse<LogResponse> adminList(LocalDate from, LocalDate to, Long employeeId, Long departmentId, LogStatus status, int page, int size) {
    return PageResponse.from(logs.findAll(spec(employeeId, departmentId, from, to, status), PageUtil.of(page, size, SORT)).map(l -> LogResponse.from(l, false, true))); }
  @Transactional(readOnly = true)
  public LogResponse adminGet(Long id) { return LogResponse.from(logs.findById(id).filter(DailyLog::isActive).orElseThrow(() -> ApiException.notFound("Log not found")), true, true); }
  public LogResponse adminEdit(AuthUser admin, Long id, LogRequest req) {   // admin may edit any time (audited)
    DailyLog log = logs.findById(id).filter(DailyLog::isActive).orElseThrow(() -> ApiException.notFound("Log not found"));
    apply(log, req); audit.log(admin.id(), "LOG_EDITED", "DAILY_LOG", id, "by=admin, owner=" + log.getUser().getId() + ", date=" + log.getLogDate()); return LogResponse.from(log, true, true); }
  public void adminDelete(AuthUser admin, Long id) {   // soft delete only
    DailyLog log = logs.findById(id).orElseThrow(() -> ApiException.notFound("Log not found"));
    if (log.isActive()) { log.setActive(false); audit.log(admin.id(), "LOG_DELETED", "DAILY_LOG", id, "date=" + log.getLogDate()); } }
  @Transactional(readOnly = true)
  public List<MissingEmployee> missing(LocalDate date) {
    return users.findMissing(date).stream().map(u -> new MissingEmployee(u.getId(), u.getName(), u.getEmail(), u.getDepartment() == null ? null : u.getDepartment().getName())).toList(); }

  /** FR-ADM-003: approve / reject (optional reason). Audited. */
  public LogResponse review(AuthUser admin, Long id, ReviewStatus decision, String reason) {
    DailyLog log = logs.findById(id).filter(DailyLog::isActive).orElseThrow(() -> ApiException.notFound("Log not found"));
    log.setReviewStatus(decision); log.setReviewReason(decision == ReviewStatus.REJECTED ? Sanitizer.optional(reason) : null);
    log.setReviewedBy(admin.id()); log.setReviewedAt(Instant.now());
    audit.log(admin.id(), decision == ReviewStatus.APPROVED ? "LOG_APPROVED" : "LOG_REJECTED", "DAILY_LOG", id, log.getReviewReason() == null ? null : "reason=" + log.getReviewReason());
    return LogResponse.from(log, true, true); }

  // ---------------- helpers ----------------
  private static final Sort SORT = Sort.by(Sort.Direction.DESC, "logDate").and(Sort.by(Sort.Direction.DESC, "id"));
  private void apply(DailyLog log, LogRequest r) {
    String summary = Sanitizer.text(r.workSummary()); if (summary == null || summary.isEmpty()) throw ApiException.badRequest("Work summary is required");
    log.setWorkSummary(summary); log.setTotalHours(r.totalHours()); log.setChallenges(Sanitizer.optional(r.challenges())); log.setNextDayPlan(Sanitizer.optional(r.nextDayPlan())); log.setRemarks(Sanitizer.optional(r.remarks()));
    log.getTasks().clear();   // orphanRemoval deletes the old tasks
    if (r.tasks() != null) r.tasks().forEach(t -> {
      String title = Sanitizer.line(t.title()); if (title == null || title.isEmpty()) throw ApiException.badRequest("Task title is required");
      log.getTasks().add(Task.builder().dailyLog(log).title(title).description(Sanitizer.optional(t.description())).status(t.status()).hours(t.hours()).build()); }); }
  private Specification<DailyLog> spec(Long userId, Long departmentId, LocalDate from, LocalDate to, LogStatus status) {
    return (r, q, cb) -> {
      List<Predicate> p = new ArrayList<>(); p.add(cb.isTrue(r.get("active")));   // soft-deleted logs never listed
      if (userId != null) p.add(cb.equal(r.get("user").get("id"), userId));
      if (departmentId != null) p.add(cb.equal(r.get("user").get("department").get("id"), departmentId));
      if (from != null) p.add(cb.greaterThanOrEqualTo(r.get("logDate"), from));
      if (to != null) p.add(cb.lessThanOrEqualTo(r.get("logDate"), to));
      if (status != null) p.add(cb.equal(r.get("status"), status));
      return cb.and(p.toArray(new Predicate[0])); }; }
}
