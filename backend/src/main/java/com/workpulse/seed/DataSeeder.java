package com.workpulse.seed;
import com.workpulse.domain.*; import com.workpulse.repository.*; import lombok.RequiredArgsConstructor; import org.springframework.beans.factory.annotation.Value; import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile; import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.stereotype.Component; import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.time.*; import java.util.*;
/** Dev/test data only (never runs under the "prod" profile). Admin: admin@workpulse.local / Admin@123, employees: Employee@123 */
@Component @Profile("!prod") @RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
  private final UserRepository users; private final DepartmentRepository depts; private final DailyLogRepository logs; private final PasswordEncoder enc;
  @Value("${app.timezone}") private String tz;
  @Override @Transactional
  public void run(String... args) {
    if (users.count() > 0) return;
    Department eng = depts.save(Department.builder().name("Engineering").description("Product engineering").build());
    Department des = depts.save(Department.builder().name("Design").description("UI/UX and branding").build());
    Department sal = depts.save(Department.builder().name("Sales").description("Sales and accounts").build());
    users.save(User.builder().name("Admin").email("admin@workpulse.local").password(enc.encode("Admin@123")).role(Role.ADMIN).department(eng).build());
    String[][] e = {{"Aarav Sharma", "aarav", "E"}, {"Priya Verma", "priya", "E"}, {"Rohan Gupta", "rohan", "E"}, {"Sneha Iyer", "sneha", "D"}, {"Karan Mehta", "karan", "D"}, {"Anjali Singh", "anjali", "S"}, {"Vikram Rao", "vikram", "S"}};
    String pwd = enc.encode("Employee@123"); LocalDate today = LocalDate.now(ZoneId.of(tz)); List<User> emps = new ArrayList<>();
    for (String[] x : e) emps.add(users.save(User.builder().name(x[0]).email(x[1] + "@workpulse.local").password(pwd).role(Role.EMPLOYEE).department(x[2].equals("E") ? eng : x[2].equals("D") ? des : sal).build()));
    for (int i = 0; i < emps.size(); i++) for (int back = 0; back <= 2; back++) {
      if (back == 0 && i == 4) continue;   // Karan Mehta has NO log for today (shows up as "missing")
      DailyLog l = DailyLog.builder().user(emps.get(i)).logDate(today.minusDays(back)).workSummary("Worked on sprint items and reviewed pending requests.")
          .totalHours(BigDecimal.valueOf(6 + (i % 3))).challenges(i % 2 == 0 ? "Waiting on client feedback" : null).nextDayPlan("Continue with the next set of tasks")
          .status(LogStatus.ON_TIME).submittedAt(Instant.now()).build();
      l.getTasks().add(Task.builder().dailyLog(l).title("Feature work").description("Implementation and testing").status(TaskStatus.COMPLETED).hours(BigDecimal.valueOf(4)).build());
      l.getTasks().add(Task.builder().dailyLog(l).title("Meetings & reviews").status(TaskStatus.IN_PROGRESS).hours(BigDecimal.valueOf(2)).build());
      logs.save(l); }
  }
}
