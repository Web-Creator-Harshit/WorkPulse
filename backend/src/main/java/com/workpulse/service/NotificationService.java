package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.repository.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.*; import java.util.*; import java.util.stream.Collectors;
/** Phase 3: admin notification centre. Derived on the fly from existing data (no extra table): today's missing logs, pending reviews, recent late logs, important audit events, repeated failed logins. */
@Service @Transactional(readOnly = true)
public class NotificationService {
  private static final Map<String, String> EVENTS = Map.of("EMPLOYEE_CREATED", "created an employee account", "EMPLOYEE_DEACTIVATED", "deactivated an employee account", "EMPLOYEE_ACTIVATED", "re-activated an employee account",
      "PASSWORD_RESET", "reset an employee password", "SETTINGS_UPDATED", "changed system settings", "REPORT_EXPORTED", "exported a report", "LOG_DELETED", "deleted a daily log");
  private final UserRepository users; private final DailyLogRepository logs; private final AuditLogRepository audits; private final SettingService settings; private final RegistrationRequestRepository signups; private final ZoneId zone;
  public NotificationService(UserRepository users, DailyLogRepository logs, AuditLogRepository audits, SettingService settings, RegistrationRequestRepository signups, @Value("${app.timezone}") String tz) {
    this.users = users; this.logs = logs; this.audits = audits; this.settings = settings; this.signups = signups; this.zone = ZoneId.of(tz); }
  public List<NotificationDto> list() {
    List<NotificationDto> out = new ArrayList<>(); Instant now = Instant.now(); LocalDate today = LocalDate.now(zone); LocalTime time = LocalTime.now(zone);
    if (ReportService.isWorkingDay(today)) {
      int missing = users.findMissing(today).size();
      if (missing > 0) {
        String sev = time.isAfter(settings.deadline()) ? "HIGH" : time.isAfter(LocalTime.parse(settings.get().reminderTime())) ? "WARNING" : "INFO";
        out.add(new NotificationDto("missing-" + today, "MISSING_LOGS", sev, "Missing work logs", missing + (missing == 1 ? " employee has" : " employees have") + " not submitted today's log.", now, "/admin/logs")); } }
    long newUsers = signups.countByStatus(RegStatus.PENDING);
    if (newUsers > 0) out.add(new NotificationDto("signups-pending", "SIGNUP_REQUESTS", "WARNING", "Sign-up requests", newUsers + (newUsers == 1 ? " person is" : " people are") + " waiting for account approval.", now, "/admin/signups"));
    long pending = logs.countByActiveTrueAndReviewStatus(ReviewStatus.PENDING);
    if (pending > 0) out.add(new NotificationDto("pending-reviews", "PENDING_REVIEWS", "INFO", "Logs awaiting review", pending + (pending == 1 ? " log is" : " logs are") + " waiting for approval.", now, "/admin/logs"));
    logs.findByLogDateBetweenAndActiveTrue(today.minusDays(3), today).stream().filter(l -> l.getStatus() == LogStatus.LATE).sorted(Comparator.comparing(DailyLog::getSubmittedAt).reversed()).limit(10)
        .forEach(l -> out.add(new NotificationDto("late-" + l.getId(), "LATE_LOG", "WARNING", "Late submission", l.getUser().getName() + " submitted the log for " + l.getLogDate() + " after the deadline.", l.getSubmittedAt(), "/logs/" + l.getId())));
    List<AuditLog> events = audits.findByTimestampAfterAndActionInOrderByTimestampDesc(now.minus(Duration.ofDays(7)), EVENTS.keySet());
    List<AuditLog> failed = audits.findByTimestampAfterAndActionInOrderByTimestampDesc(now.minus(Duration.ofHours(24)), List.of("LOGIN_FAILED"));
    Set<Long> actorIds = new HashSet<>(); events.forEach(a -> { if (a.getUserId() != null) actorIds.add(a.getUserId()); }); failed.forEach(a -> { if (a.getUserId() != null) actorIds.add(a.getUserId()); });
    Map<Long, String> names = users.findAllById(actorIds).stream().collect(Collectors.toMap(User::getId, User::getName));
    events.stream().limit(25).forEach(a -> out.add(new NotificationDto("audit-" + a.getId(), a.getAction(), "INFO", "Admin activity", names.getOrDefault(a.getUserId(), "An administrator") + " " + EVENTS.get(a.getAction()) + ".", a.getTimestamp(), "/admin/audit")));
    failed.stream().filter(a -> a.getUserId() != null).collect(Collectors.groupingBy(AuditLog::getUserId, Collectors.counting())).forEach((uid, n) -> {
      if (n >= 3) out.add(new NotificationDto("failed-logins-" + uid, "FAILED_LOGINS", "HIGH", "Repeated failed logins", n + " failed sign-in attempts for " + names.getOrDefault(uid, "an account") + " in the last 24 hours.", now, "/admin/audit")); });
    out.sort(Comparator.comparing(NotificationDto::createdAt).reversed()); return out.size() > 50 ? out.subList(0, 50) : out; }
}
