package com.workpulse.service;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.ArgumentMatchers.*; import static org.mockito.Mockito.*;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.*; import com.workpulse.security.AuthUser;
import org.junit.jupiter.api.*; import org.junit.jupiter.api.extension.ExtendWith; import org.mockito.*; import org.mockito.junit.jupiter.*; import org.mockito.quality.Strictness; import org.springframework.http.HttpStatus;
import java.math.BigDecimal; import java.time.*; import java.util.*;
@ExtendWith(MockitoExtension.class) @MockitoSettings(strictness = Strictness.LENIENT)
class DailyLogServiceTest {
  static final String TZ = "Asia/Kolkata";
  @Mock DailyLogRepository logs; @Mock UserRepository users; @Mock SettingService settings; @Mock AuditService audit;
  DailyLogService svc; User emp; AuthUser me; LocalDate today;
  @BeforeEach void setUp() {
    svc = new DailyLogService(logs, users, settings, audit, TZ); today = LocalDate.now(ZoneId.of(TZ));
    emp = User.builder().id(1L).name("Aarav").email("a@x.com").role(Role.EMPLOYEE).build(); me = new AuthUser(1L, "a@x.com", Role.EMPLOYEE);
    when(users.findById(1L)).thenReturn(Optional.of(emp)); when(logs.findByUserIdAndLogDate(eq(1L), any())).thenReturn(Optional.empty());
    when(logs.saveAndFlush(any(DailyLog.class))).thenAnswer(i -> i.getArgument(0)); when(settings.allowLate()).thenReturn(true); }
  static LogRequest req() { return new LogRequest("Worked on feature", BigDecimal.valueOf(7.5), null, null, null, List.of()); }
  void deadlineOpen() { when(settings.deadline()).thenReturn(LocalTime.MAX); }
  void deadlinePassed() { when(settings.deadline()).thenReturn(LocalTime.MIN); }
  DailyLog logOf(Long id, LocalDate date) { return DailyLog.builder().id(id).user(emp).logDate(date).workSummary("old").totalHours(BigDecimal.ONE).status(LogStatus.ON_TIME).submittedAt(Instant.now()).build(); }

  @Test void submit_duplicateSameDay_isRejectedWith409() {   // ATS-02 / FR-LOG-004
    deadlineOpen(); when(logs.findByUserIdAndLogDate(eq(1L), any())).thenReturn(Optional.of(logOf(5L, today)));
    ApiException e = assertThrows(ApiException.class, () -> svc.submit(me, req()));
    assertEquals(HttpStatus.CONFLICT, e.getStatus()); verify(logs, never()).saveAndFlush(any()); }
  @Test void submit_beforeDeadline_isOnTime() { deadlineOpen(); LogResponse r = svc.submit(me, req()); assertEquals(LogStatus.ON_TIME, r.status()); assertEquals(today, r.date()); verify(audit).log(eq(1L), eq("LOG_SUBMITTED"), eq("DAILY_LOG"), any(), anyString()); }
  @Test void submit_afterDeadline_isLate() { deadlinePassed(); assertEquals(LogStatus.LATE, svc.submit(me, req()).status()); }
  @Test void submit_afterDeadline_blockedWhenLateNotAllowed() { deadlinePassed(); when(settings.allowLate()).thenReturn(false);
    assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class, () -> svc.submit(me, req())).getStatus()); }
  @Test void submit_revivesSoftDeletedLogInsteadOfInsertingSecondRow() { deadlineOpen(); DailyLog deleted = logOf(8L, today); deleted.setActive(false);
    when(logs.findByUserIdAndLogDate(eq(1L), any())).thenReturn(Optional.of(deleted)); svc.submit(me, req()); assertTrue(deleted.isActive()); verify(logs).saveAndFlush(deleted); }
  @Test void getOwn_otherEmployeesLog_returns404_andQueriesByTokenUserId() {   // ATS-04 / FR-AUTH-003
    when(logs.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());
    assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class, () -> svc.getOwn(me, 99L)).getStatus());
    verify(logs).findByIdAndUserId(99L, 1L); verify(logs, never()).findById(any()); }
  @Test void editOwn_afterDeadline_isForbidden() {   // ATS-05
    deadlinePassed(); when(logs.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(logOf(5L, today)));
    assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class, () -> svc.editOwn(me, 5L, req())).getStatus()); }
  @Test void editOwn_yesterdaysLog_isForbiddenEvenBeforeDeadline() { deadlineOpen(); when(logs.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(logOf(5L, today.minusDays(1))));
    assertThrows(ApiException.class, () -> svc.editOwn(me, 5L, req())); }
  @Test void editOwn_beforeDeadline_updatesAndResetsReview() { deadlineOpen(); DailyLog l = logOf(5L, today); l.setReviewStatus(ReviewStatus.REJECTED); when(logs.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(l));
    LogResponse r = svc.editOwn(me, 5L, req()); assertEquals("Worked on feature", r.workSummary()); assertEquals(ReviewStatus.PENDING, l.getReviewStatus()); verify(audit).log(eq(1L), eq("LOG_EDITED"), eq("DAILY_LOG"), eq(5L), anyString()); }
  @Test void adminDelete_isSoft() { AuthUser admin = new AuthUser(9L, "ad@x.com", Role.ADMIN); DailyLog l = logOf(7L, today); when(logs.findById(7L)).thenReturn(Optional.of(l));
    svc.adminDelete(admin, 7L); assertFalse(l.isActive()); verify(logs, never()).delete(any(DailyLog.class)); verify(audit).log(eq(9L), eq("LOG_DELETED"), eq("DAILY_LOG"), eq(7L), anyString()); }
  @Test void review_reject_storesTrimmedReasonAndAudits() { AuthUser admin = new AuthUser(9L, "ad@x.com", Role.ADMIN); DailyLog l = logOf(7L, today); when(logs.findById(7L)).thenReturn(Optional.of(l));
    LogResponse r = svc.review(admin, 7L, ReviewStatus.REJECTED, "  too vague "); assertEquals(ReviewStatus.REJECTED, r.reviewStatus()); assertEquals("too vague", r.reviewReason()); verify(audit).log(eq(9L), eq("LOG_REJECTED"), eq("DAILY_LOG"), eq(7L), anyString()); }
  @Test void review_approve_clearsReason() { AuthUser admin = new AuthUser(9L, "ad@x.com", Role.ADMIN); DailyLog l = logOf(7L, today); l.setReviewReason("old"); when(logs.findById(7L)).thenReturn(Optional.of(l));
    assertNull(svc.review(admin, 7L, ReviewStatus.APPROVED, "ignored").reviewReason()); }
}
