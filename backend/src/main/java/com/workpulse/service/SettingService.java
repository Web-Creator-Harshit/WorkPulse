package com.workpulse.service;
import com.workpulse.domain.SystemSetting; import com.workpulse.dto.Dtos.SettingsDto; import com.workpulse.repository.SystemSettingRepository; import com.workpulse.security.AuthUser;
import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.time.*; import java.time.format.DateTimeParseException;
@Service @RequiredArgsConstructor @Transactional
public class SettingService {
  static final String DEADLINE = "daily_deadline_time", LATE = "allow_late_submission", REM_ON = "reminder_enabled", REM_TIME = "reminder_time", DIGEST = "digest_threshold_percent";
  private final SystemSettingRepository repo; private final AuditService audit;
  private String val(String key, String def) { return repo.findById(key).map(SystemSetting::getValue).orElse(def); }
  private LocalTime time(String key, LocalTime def) { try { return LocalTime.parse(val(key, def.toString())); } catch (DateTimeParseException e) { return def; } }
  @Transactional(readOnly = true) public LocalTime deadline() { return time(DEADLINE, LocalTime.of(19, 0)); }
  @Transactional(readOnly = true) public boolean allowLate() { return Boolean.parseBoolean(val(LATE, "true")); }
  @Transactional(readOnly = true)
  public SettingsDto get() {
    int pct; try { pct = Integer.parseInt(val(DIGEST, "20")); } catch (NumberFormatException e) { pct = 20; }
    return new SettingsDto(deadline().toString(), allowLate(), Boolean.parseBoolean(val(REM_ON, "true")), time(REM_TIME, LocalTime.of(18, 30)).toString(), pct); }
  public SettingsDto update(AuthUser admin, SettingsDto d) {
    put(DEADLINE, LocalTime.parse(d.deadlineTime()).toString()); put(LATE, String.valueOf(d.allowLateSubmission())); put(REM_ON, String.valueOf(d.reminderEnabled()));
    put(REM_TIME, LocalTime.parse(d.reminderTime()).toString()); put(DIGEST, String.valueOf(d.digestThresholdPercent()));
    audit.log(admin.id(), "SETTINGS_UPDATED", "SYSTEM_SETTINGS", null, "deadline=" + d.deadlineTime() + ", allowLate=" + d.allowLateSubmission() + ", reminder=" + d.reminderEnabled() + "@" + d.reminderTime() + ", digest>=" + d.digestThresholdPercent() + "%");
    return get(); }
  private void put(String key, String value) {
    SystemSetting s = repo.findById(key).orElseGet(() -> { SystemSetting n = new SystemSetting(); n.setKey(key); return n; });
    s.setValue(value); s.setUpdatedAt(Instant.now()); repo.save(s); }
}
