package com.workpulse.service;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*;
import org.junit.jupiter.api.Test; import java.math.BigDecimal; import java.time.LocalDate; import java.util.List;
class ReportServiceTest {
  UserRepository users = mock(UserRepository.class); DailyLogRepository logs = mock(DailyLogRepository.class); ReportService svc = new ReportService(users, logs, "Asia/Kolkata");
  @Test void workingDays_skipsWeekends() { assertEquals(5, ReportService.workingDays(LocalDate.of(2025, 1, 6), LocalDate.of(2025, 1, 12))); }   // Mon..Sun
  DailyLog log(User u, int day, LogStatus s, double h) { return DailyLog.builder().user(u).logDate(LocalDate.of(2025, 1, day)).status(s).totalHours(BigDecimal.valueOf(h)).build(); }
  @Test void summary_countsSubmittedLateMissingAndHours() {
    User a = User.builder().id(1L).name("Aarav").role(Role.EMPLOYEE).build(), b = User.builder().id(2L).name("Priya").role(Role.EMPLOYEE).build();
    when(users.findByRoleAndActiveTrue(Role.EMPLOYEE)).thenReturn(List.of(b, a));
    when(logs.findByLogDateBetweenAndActiveTrue(LocalDate.of(2025, 1, 6), LocalDate.of(2025, 1, 10))).thenReturn(List.of(log(a, 6, LogStatus.ON_TIME, 8), log(a, 7, LogStatus.LATE, 7), log(a, 8, LogStatus.ON_TIME, 6)));
    ReportResponse r = svc.summary(LocalDate.of(2025, 1, 6), LocalDate.of(2025, 1, 10), null, null);
    assertEquals(5, r.workingDays()); ReportRow ra = r.rows().get(0), rb = r.rows().get(1);   // sorted by name
    assertEquals("Aarav", ra.employee()); assertEquals(3, ra.submitted()); assertEquals(1, ra.late()); assertEquals(2, ra.missing()); assertEquals(0, new BigDecimal("21").compareTo(ra.totalHours())); assertEquals(0, new BigDecimal("7.0").compareTo(ra.avgHours()));
    assertEquals(0, rb.submitted()); assertEquals(5, rb.missing()); }
  @Test void summary_rejectsInvalidRanges() {
    assertThrows(ApiException.class, () -> svc.summary(LocalDate.of(2025, 2, 1), LocalDate.of(2025, 1, 1), null, null));
    assertThrows(ApiException.class, () -> svc.summary(LocalDate.of(2020, 1, 1), LocalDate.of(2025, 1, 1), null, null)); }
}
