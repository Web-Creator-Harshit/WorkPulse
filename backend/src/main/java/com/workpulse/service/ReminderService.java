package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.SettingsDto; import com.workpulse.repository.UserRepository; import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider; import org.springframework.beans.factory.annotation.Value; import org.springframework.mail.*; import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service; import java.time.*; import java.time.temporal.ChronoUnit; import java.util.List;
/** FR-NOT-001/002. Runs every minute; fires once per working day at reminder_time (to missing employees) and at deadline (digest to admins).
 *  Email is sent only if SPRING_MAIL_HOST is configured; otherwise the message is just logged. In-memory "already sent" guard => run ONE instance, or move the guard to DB/Redis when scaling out. */
@Service @Slf4j
public class ReminderService {
  private final UserRepository users; private final SettingService settings; private final ObjectProvider<JavaMailSender> mail; private final ZoneId zone; private final String from;
  private LocalDate lastReminder, lastDigest;
  public ReminderService(UserRepository users, SettingService settings, ObjectProvider<JavaMailSender> mail, @Value("${app.timezone}") String tz, @Value("${app.mail.from}") String from) {
    this.users = users; this.settings = settings; this.mail = mail; this.zone = ZoneId.of(tz); this.from = from; }
  @Scheduled(cron = "0 * * * * *")
  public void tick() {
    try {
      ZonedDateTime now = ZonedDateTime.now(zone); LocalDate today = now.toLocalDate(); DayOfWeek w = today.getDayOfWeek();
      if (w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY) return;
      SettingsDto cfg = settings.get(); if (!cfg.reminderEnabled()) return;
      LocalTime t = now.toLocalTime().truncatedTo(ChronoUnit.MINUTES);
      if (t.equals(LocalTime.parse(cfg.reminderTime())) && !today.equals(lastReminder)) { lastReminder = today; remind(today, cfg.deadlineTime()); }
      if (t.equals(LocalTime.parse(cfg.deadlineTime())) && !today.equals(lastDigest)) { lastDigest = today; digest(today, cfg.digestThresholdPercent()); }
    } catch (Exception e) { log.error("Reminder job failed", e); } }
  void remind(LocalDate day, String deadline) {
    List<User> missing = users.findMissing(day); log.info("Sending {} missing-log reminders", missing.size());
    missing.forEach(u -> send(u.getEmail(), "WorkPulse: Today's work log is pending", "Hello " + u.getName() + ",\n\nYour work log for today has not been submitted yet. Please submit it before " + deadline + ".\n\n- WorkPulse")); }
  void digest(LocalDate day, int thresholdPercent) {
    int total = users.findByRoleAndActiveTrue(Role.EMPLOYEE).size(), missing = users.findMissing(day).size(); int pct = total == 0 ? 0 : missing * 100 / total;
    if (pct < thresholdPercent) return;
    users.findByRoleAndActiveTrue(Role.ADMIN).forEach(a -> send(a.getEmail(), "WorkPulse alert: " + pct + "% logs missing", missing + " / " + total + " employees did not submit their log for " + day + ".")); }
  private void send(String to, String subject, String body) {
    JavaMailSender s = mail.getIfAvailable();
    if (s == null) { log.info("[mail not configured] to={} subject={}", to, subject); return; }
    try { SimpleMailMessage m = new SimpleMailMessage(); m.setFrom(from); m.setTo(to); m.setSubject(subject); m.setText(body); s.send(m); }
    catch (MailException e) { log.warn("Mail to {} failed: {}", to, e.getMessage()); } }
}
