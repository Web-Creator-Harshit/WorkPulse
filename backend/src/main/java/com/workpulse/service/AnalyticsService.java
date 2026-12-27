package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.math.*; import java.time.*; import java.util.*; import java.util.stream.Collectors;
/** Phase 3: admin analytics + per-employee performance snapshot. Only COMPLETED working days (Mon-Fri) count: today counts only after the deadline. Expected = active employees x working days. */
@Service @Transactional(readOnly = true)
public class AnalyticsService {
  private final UserRepository users; private final DailyLogRepository logs; private final SettingService settings; private final ZoneId zone;
  public AnalyticsService(UserRepository users, DailyLogRepository logs, SettingService settings, @Value("${app.timezone}") String tz) { this.users = users; this.logs = logs; this.settings = settings; this.zone = ZoneId.of(tz); }
  private LocalDate today() { return LocalDate.now(zone); }
  /** Last day that can already be judged: today once the deadline has passed, otherwise yesterday. */
  private LocalDate cutoff() { return LocalTime.now(zone).isAfter(settings.deadline()) ? today() : today().minusDays(1); }
  static BigDecimal pct(long part, long whole) { return whole == 0 ? BigDecimal.ZERO.setScale(1) : BigDecimal.valueOf(part * 100).divide(BigDecimal.valueOf(whole), 1, RoundingMode.HALF_UP); }
  static BigDecimal avg(BigDecimal total, long n) { return n == 0 ? BigDecimal.ZERO.setScale(1) : total.divide(BigDecimal.valueOf(n), 1, RoundingMode.HALF_UP); }
  private static BigDecimal hours(Collection<DailyLog> ls) { return ls.stream().map(DailyLog::getTotalHours).reduce(BigDecimal.ZERO, BigDecimal::add); }
  private static long late(Collection<DailyLog> ls) { return ls.stream().filter(l -> l.getStatus() == LogStatus.LATE).count(); }

  public AnalyticsResponse overview(int days) {
    int d = Math.min(Math.max(days, 1), 180); LocalDate to = today(), from = to.minusDays(d - 1L), cut = cutoff();
    List<User> emps = users.findByRoleAndActiveTrue(Role.EMPLOYEE); Set<Long> ids = emps.stream().map(User::getId).collect(Collectors.toSet());
    Map<LocalDate, List<DailyLog>> byDate = logs.findByLogDateBetweenAndActiveTrue(from, to).stream().filter(l -> ids.contains(l.getUser().getId())).collect(Collectors.groupingBy(DailyLog::getLogDate));
    List<AnalyticsPoint> daily = new ArrayList<>(); List<DailyLog> counted = new ArrayList<>();
    for (LocalDate x = from; !x.isAfter(cut); x = x.plusDays(1)) {
      if (!ReportService.isWorkingDay(x)) continue;
      List<DailyLog> ls = byDate.getOrDefault(x, List.of()); counted.addAll(ls);
      daily.add(new AnalyticsPoint(x, emps.size(), ls.size(), late(ls))); }
    long wd = daily.size(), expected = wd * emps.size();
    Map<String, List<User>> byDept = emps.stream().collect(Collectors.groupingBy(u -> u.getDepartment() == null ? "Unassigned" : u.getDepartment().getName(), TreeMap::new, Collectors.toList()));
    List<DeptStat> depts = byDept.entrySet().stream().map(en -> {
      Set<Long> dIds = en.getValue().stream().map(User::getId).collect(Collectors.toSet()); List<DailyLog> dl = counted.stream().filter(l -> dIds.contains(l.getUser().getId())).toList();
      long exp = wd * en.getValue().size(), sub = dl.size(), lt = late(dl);
      return new DeptStat(en.getKey(), en.getValue().size(), exp, sub, lt, pct(sub, exp), pct(lt, sub), avg(hours(dl), sub)); }).toList();
    long submitted = counted.size(), late = late(counted);
    return new AnalyticsResponse(new AnalyticsSummary(from, cut, wd, emps.size(), expected, submitted, late, pct(submitted, expected), pct(late, submitted), avg(hours(counted), submitted), logs.countByActiveTrueAndReviewStatus(ReviewStatus.PENDING)), daily, depts); }

  /** On-time %, average hours and missing days for the last 30 and 90 days (calendar window ending today). */
  public PerformanceResponse performance(Long employeeId) {
    User u = users.findById(employeeId).orElseThrow(() -> ApiException.notFound("Employee not found")); LocalDate today = today(), cut = cutoff(); List<PerformanceWindow> ws = new ArrayList<>();
    for (int d : new int[] {30, 90}) {
      LocalDate from = today.minusDays(d - 1L);
      List<DailyLog> ls = logs.findByUserIdAndLogDateBetweenAndActiveTrue(u.getId(), from, today).stream().filter(l -> ReportService.isWorkingDay(l.getLogDate()) && !l.getLogDate().isAfter(cut)).toList();
      long wd = cut.isBefore(from) ? 0 : ReportService.workingDays(from, cut), sub = ls.size(), late = late(ls), onTime = sub - late;
      ws.add(new PerformanceWindow(d, from, today, wd, sub, onTime, late, Math.max(0, wd - sub), pct(onTime, wd), pct(sub, wd), avg(hours(ls), sub))); }
    return new PerformanceResponse(u.getId(), u.getName(), u.getDepartment() == null ? null : u.getDepartment().getName(), u.isActive(), ws); }
}
