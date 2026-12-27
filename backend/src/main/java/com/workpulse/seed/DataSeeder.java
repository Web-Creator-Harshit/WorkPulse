package com.workpulse.seed;
import com.workpulse.domain.*; import com.workpulse.repository.*; import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j; import org.springframework.beans.factory.annotation.Value; import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment; import org.springframework.core.env.Profiles; import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.stereotype.Component; import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.time.*; import java.util.*; import java.util.regex.Pattern;
/** First-run bootstrap. NO credentials live in the source code: the first admin comes from SEED_ADMIN_EMAIL / SEED_ADMIN_PASSWORD (any profile) and
 *  optional demo data (employees + sample logs, never in prod) from SEED_DEMO_DATA=true + SEED_DEMO_PASSWORD. Only runs while the users table is empty. */
@Component @RequiredArgsConstructor @Slf4j
public class DataSeeder implements CommandLineRunner {
  private static final Pattern STRONG = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$");
  private final UserRepository users; private final DepartmentRepository depts; private final DailyLogRepository logs; private final PasswordEncoder enc; private final Environment env;
  @Value("${app.timezone}") private String tz;
  @Value("${app.seed.admin-email:}") private String adminEmail; @Value("${app.seed.admin-password:}") private String adminPassword; @Value("${app.seed.admin-name:Admin}") private String adminName;
  @Value("${app.seed.demo-data:false}") private boolean demoData; @Value("${app.seed.demo-password:}") private String demoPassword;
  @Override @Transactional
  public void run(String... args) {
    if (users.count() > 0) return;
    if (adminEmail.isBlank() || adminPassword.isBlank()) { log.warn("No users exist and SEED_ADMIN_EMAIL / SEED_ADMIN_PASSWORD are not set, so nobody can sign in. Set both and restart to create the first admin."); return; }
    if (adminPassword.startsWith("<") || !STRONG.matcher(adminPassword).matches()) throw new IllegalStateException("SEED_ADMIN_PASSWORD must be 8-72 characters with an upper-case letter, a lower-case letter and a number");
    Department eng = depts.count() == 0 ? depts.save(Department.builder().name("Engineering").description("Product engineering").build()) : depts.findAll().get(0);
    Department des = depts.findAll().stream().filter(d -> d.getName().equals("Design")).findFirst().orElseGet(() -> depts.save(Department.builder().name("Design").description("UI/UX and branding").build()));
    Department sal = depts.findAll().stream().filter(d -> d.getName().equals("Sales")).findFirst().orElseGet(() -> depts.save(Department.builder().name("Sales").description("Sales and accounts").build()));
    users.save(User.builder().name(adminName.isBlank() ? "Admin" : adminName.trim()).email(adminEmail.trim().toLowerCase()).password(enc.encode(adminPassword)).role(Role.ADMIN).department(eng).mustChangePassword(true).build());
    log.info("Created the first admin account ({}). The password must be changed at first login.", adminEmail.trim().toLowerCase());
    if (!demoData) return;
    if (env.acceptsProfiles(Profiles.of("prod"))) { log.warn("SEED_DEMO_DATA is ignored under the prod profile."); return; }
    if (!STRONG.matcher(demoPassword).matches()) { log.warn("SEED_DEMO_DATA=true but SEED_DEMO_PASSWORD is missing or too weak (8-72 chars, upper + lower case + number): demo data skipped."); return; }
    String[][] e = {{"Aarav Sharma", "aarav", "E"}, {"Priya Verma", "priya", "E"}, {"Rohan Gupta", "rohan", "E"}, {"Sneha Iyer", "sneha", "D"}, {"Karan Mehta", "karan", "D"}, {"Anjali Singh", "anjali", "S"}, {"Vikram Rao", "vikram", "S"}};
    String pwd = enc.encode(demoPassword); LocalDate today = LocalDate.now(ZoneId.of(tz)); List<User> emps = new ArrayList<>();
    for (String[] x : e) emps.add(users.save(User.builder().name(x[0]).email(x[1] + "@workpulse.local").password(pwd).role(Role.EMPLOYEE).department(x[2].equals("E") ? eng : x[2].equals("D") ? des : sal).build()));
    for (int i = 0; i < emps.size(); i++) for (int back = 0; back <= 2; back++) {
      if (back == 0 && i == 4) continue;   // Karan Mehta has NO log for today (shows up as "missing")
      DailyLog l = DailyLog.builder().user(emps.get(i)).logDate(today.minusDays(back)).workSummary("Worked on sprint items and reviewed pending requests.")
          .totalHours(BigDecimal.valueOf(6 + (i % 3))).challenges(i % 2 == 0 ? "Waiting on client feedback" : null).nextDayPlan("Continue with the next set of tasks")
          .status(LogStatus.ON_TIME).submittedAt(Instant.now()).build();
      l.getTasks().add(Task.builder().dailyLog(l).title("Feature work").description("Implementation and testing").status(TaskStatus.COMPLETED).hours(BigDecimal.valueOf(4)).build());
      l.getTasks().add(Task.builder().dailyLog(l).title("Meetings & reviews").status(TaskStatus.IN_PROGRESS).hours(BigDecimal.valueOf(2)).build());
      logs.save(l); }
    log.info("Demo data created: 7 employees (@workpulse.local) with the password from SEED_DEMO_PASSWORD.");
  }
}
