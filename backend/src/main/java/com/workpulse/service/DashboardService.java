package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.repository.*; import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.math.BigDecimal; import java.time.*; import java.util.*;
@Service @Transactional(readOnly = true)
public class DashboardService {
  private final UserRepository users; private final DailyLogRepository logs; private final ZoneId zone;
  public DashboardService(UserRepository users, DailyLogRepository logs, @Value("${app.timezone}") String tz) { this.users = users; this.logs = logs; this.zone = ZoneId.of(tz); }
  /** Stats are for TODAY; totalHours = hours logged today by active employees. */
  public DashboardResponse today() {
    LocalDate today = LocalDate.now(zone);
    List<User> employees = users.findByRoleAndActiveTrue(Role.EMPLOYEE);
    Map<Long, DailyLog> byUser = new HashMap<>();
    logs.findByLogDateAndActiveTrue(today).forEach(l -> byUser.put(l.getUser().getId(), l));
    BigDecimal total = BigDecimal.ZERO; List<ActivityRow> rows = new ArrayList<>(); long submitted = 0;
    for (User u : employees) {
      DailyLog l = byUser.get(u.getId()); String dept = u.getDepartment() == null ? null : u.getDepartment().getName();
      if (l != null) { submitted++; total = total.add(l.getTotalHours()); rows.add(new ActivityRow(u.getId(), u.getName(), dept, "SUBMITTED", l.getTotalHours(), l.getId())); }
      else rows.add(new ActivityRow(u.getId(), u.getName(), dept, "MISSING", null, null)); }
    rows.sort(Comparator.comparing((ActivityRow r) -> r.status().equals("SUBMITTED")).thenComparing(ActivityRow::name));   // missing first
    return new DashboardResponse(employees.size(), submitted, employees.size() - submitted, total, rows); }
}
