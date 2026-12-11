package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.math.*; import java.time.*; import java.time.temporal.ChronoUnit; import java.util.*; import java.util.stream.Collectors;
@Service @Transactional(readOnly = true)
public class ReportService {
  private final UserRepository users; private final DailyLogRepository logs; private final ZoneId zone;
  public ReportService(UserRepository users, DailyLogRepository logs, @Value("${app.timezone}") String tz) { this.users = users; this.logs = logs; this.zone = ZoneId.of(tz); }
  static boolean isWorkingDay(LocalDate d) { DayOfWeek w = d.getDayOfWeek(); return w != DayOfWeek.SATURDAY && w != DayOfWeek.SUNDAY; }   // SRS 2.5: Mon-Fri
  public static long workingDays(LocalDate from, LocalDate to) { long n = 0; for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) if (isWorkingDay(d)) n++; return n; }
  /** FR-RPT-001/003: per-employee submitted / late / missing / hours for a date range. MISSING = working days (up to today) without a log. */
  public ReportResponse summary(LocalDate from, LocalDate to, Long employeeId, Long departmentId) {
    if (from == null || to == null) throw ApiException.badRequest("Both 'from' and 'to' dates are required");
    if (from.isAfter(to)) throw ApiException.badRequest("'From' date must be on or before 'To' date");
    if (ChronoUnit.DAYS.between(from, to) > 366) throw ApiException.badRequest("Maximum allowed date range is 1 year");
    LocalDate today = LocalDate.now(zone), effectiveTo = to.isAfter(today) ? today : to;   // future days are not "missing"
    long wd = effectiveTo.isBefore(from) ? 0 : workingDays(from, effectiveTo);
    Map<Long, List<DailyLog>> byUser = logs.findByLogDateBetweenAndActiveTrue(from, to).stream().collect(Collectors.groupingBy(l -> l.getUser().getId()));
    List<ReportRow> rows = users.findByRoleAndActiveTrue(Role.EMPLOYEE).stream()
        .filter(u -> employeeId == null || u.getId().equals(employeeId))
        .filter(u -> departmentId == null || (u.getDepartment() != null && u.getDepartment().getId().equals(departmentId)))
        .sorted(Comparator.comparing(User::getName)).map(u -> {
          List<DailyLog> ls = byUser.getOrDefault(u.getId(), List.of()); long submitted = ls.size();
          long late = ls.stream().filter(l -> l.getStatus() == LogStatus.LATE).count();
          long onWorkingDays = ls.stream().filter(l -> isWorkingDay(l.getLogDate()) && !l.getLogDate().isAfter(effectiveTo)).count();
          BigDecimal total = ls.stream().map(DailyLog::getTotalHours).reduce(BigDecimal.ZERO, BigDecimal::add);
          BigDecimal avg = submitted == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(submitted), 1, RoundingMode.HALF_UP);
          return new ReportRow(u.getId(), u.getName(), u.getDepartment() == null ? null : u.getDepartment().getName(), wd, submitted, late, Math.max(0, wd - onWorkingDays), total, avg); }).toList();
    return new ReportResponse(from, to, wd, rows); }
}
