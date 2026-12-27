package com.workpulse.dto;
import com.workpulse.domain.*; import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page; import java.math.BigDecimal; import java.time.*; import java.util.List;
public final class Dtos {
  private Dtos() { }
  /** Names / titles may not contain angle brackets (defence in depth against markup injection; React also escapes on output). */
  public static final String NO_ANGLE_BRACKETS = "^[^<>]*$";
  /** Password policy: 8-72 chars with at least one lower-case letter, one upper-case letter and one digit (72 = BCrypt limit). */
  public static final String STRONG_PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$";
  public static final String STRONG_PASSWORD_MSG = "must be 8-72 characters with an upper-case letter, a lower-case letter and a number";
  public record LoginRequest(@NotBlank @Email @Size(max = 150) String email, @NotBlank @Size(max = 72) String password) { }
  public record UserInfo(Long id, String name, String email, String role, Long departmentId, String department, boolean active, boolean mustChangePassword, String jobRole) {
    public static UserInfo from(User u) { return new UserInfo(u.getId(), u.getName(), u.getEmail(), u.getRole().name(),
            u.getDepartment() == null ? null : u.getDepartment().getId(), u.getDepartment() == null ? null : u.getDepartment().getName(), u.isActive(), u.isMustChangePassword(), u.getJobRole() == null ? null : u.getJobRole().label()); } }
  // ---- self sign-up with admin approval ----
  /** The requester picks a job title only; the account permission is never chosen by the requester (approved accounts are always EMPLOYEE). */
  public record SignupRequest(@NotBlank @Size(min = 2, max = 100) @Pattern(regexp = NO_ANGLE_BRACKETS, message = "must not contain < or >") String name, @NotBlank @Email @Size(max = 150) String email,
                              @NotBlank @Pattern(regexp = STRONG_PASSWORD, message = STRONG_PASSWORD_MSG) String password, @NotBlank @Size(max = 40) String jobRole) { }
  public record MessageResponse(String message) { }
  public record ApproveSignupRequest(Long departmentId) { }
  public record RejectSignupRequest(@Size(max = 500) String reason) { }
  public record SignupRequestInfo(Long id, String name, String email, String jobRoleCode, String jobRole, String status, String reviewReason, String reviewedBy, Instant createdAt, Instant reviewedAt) { }
  public record LoginResponse(String token, UserInfo user) { }
  public record EmployeeRequest(@NotBlank @Size(min = 2, max = 100) @Pattern(regexp = NO_ANGLE_BRACKETS, message = "must not contain < or >") String name, @NotBlank @Email @Size(max = 150) String email, Long departmentId,
                                Role role, @Pattern(regexp = STRONG_PASSWORD, message = STRONG_PASSWORD_MSG) String password) { }   // password required on create only
  public record ResetPasswordRequest(@Pattern(regexp = STRONG_PASSWORD, message = STRONG_PASSWORD_MSG) String newPassword) { }
  public record TemporaryPasswordResponse(String temporaryPassword) { }
  public record ChangePasswordRequest(@NotBlank @Size(max = 72) String currentPassword, @NotBlank @Pattern(regexp = STRONG_PASSWORD, message = STRONG_PASSWORD_MSG) String newPassword) { }
  public record DepartmentDto(Long id, String name, String description) { }
  public record TaskDto(@NotBlank @Size(max = 200) @Pattern(regexp = NO_ANGLE_BRACKETS, message = "must not contain < or >") String title, @Size(max = 2000) String description, @NotNull TaskStatus status,
                        @NotNull @DecimalMin("0") @DecimalMax("16") @Digits(integer = 3, fraction = 1) BigDecimal hours) { }
  public record LogRequest(@NotBlank @Size(max = 5000) String workSummary, @NotNull @DecimalMin(value = "0.5", message = "must be at least 0.5") @DecimalMax(value = "16", message = "must be at most 16") @Digits(integer = 3, fraction = 1, message = "only one decimal place allowed") BigDecimal totalHours,
                           @Size(max = 5000) String challenges, @Size(max = 5000) String nextDayPlan, @Size(max = 5000) String remarks, @Valid @Size(max = 50, message = "at most 50 tasks per log") List<TaskDto> tasks) { }
  public record LogResponse(Long id, LocalDate date, Long employeeId, String employeeName, String department, String workSummary, BigDecimal totalHours,
                            String challenges, String nextDayPlan, String remarks, LogStatus status, Instant submittedAt, boolean editable, ReviewStatus reviewStatus, String reviewReason, List<TaskDto> tasks) {
    public static LogResponse from(DailyLog l, boolean withTasks, boolean editable) {
      User u = l.getUser();
      return new LogResponse(l.getId(), l.getLogDate(), u.getId(), u.getName(), u.getDepartment() == null ? null : u.getDepartment().getName(), l.getWorkSummary(),
              l.getTotalHours(), l.getChallenges(), l.getNextDayPlan(), l.getRemarks(), l.getStatus(), l.getSubmittedAt(), editable, l.getReviewStatus(), l.getReviewReason(),
              withTasks ? l.getTasks().stream().map(t -> new TaskDto(t.getTitle(), t.getDescription(), t.getStatus(), t.getHours())).toList() : null); } }
  public record SettingsDto(@NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "must be HH:mm") String deadlineTime, @NotNull Boolean allowLateSubmission, @NotNull Boolean reminderEnabled,
                            @NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "must be HH:mm") String reminderTime, @NotNull @Min(0) @Max(100) Integer digestThresholdPercent) { }
  public record RejectRequest(@Size(max = 500) String reason) { }
  public record ReportRow(Long employeeId, String employee, String department, long workingDays, long submitted, long late, long missing, BigDecimal totalHours, BigDecimal avgHours) { }
  public record ReportResponse(LocalDate from, LocalDate to, long workingDays, List<ReportRow> rows) { }
  public record AuditDto(Long id, Long userId, String userName, String action, String entity, Long entityId, Instant timestamp, String details) { }
  public record MissingEmployee(Long id, String name, String email, String department) { }
  public record ActivityRow(Long employeeId, String name, String department, String status, BigDecimal hours, Long logId) { }
  public record DashboardResponse(long totalEmployees, long submittedToday, long missingToday, BigDecimal totalHours, List<ActivityRow> activity) { }
  // ---- Phase 3: analytics, performance snapshot, notifications ----
  public record AnalyticsPoint(LocalDate date, long expected, long submitted, long late) { }
  public record DeptStat(String department, long employees, long expected, long submitted, long late, BigDecimal submissionRate, BigDecimal lateRate, BigDecimal avgHours) { }
  public record AnalyticsSummary(LocalDate from, LocalDate to, long workingDays, long employees, long expected, long submitted, long late, BigDecimal submissionRate, BigDecimal lateRate, BigDecimal avgHours, long pendingReviews) { }
  public record AnalyticsResponse(AnalyticsSummary summary, List<AnalyticsPoint> daily, List<DeptStat> departments) { }
  public record PerformanceWindow(int days, LocalDate from, LocalDate to, long workingDays, long submitted, long onTime, long late, long missing, BigDecimal onTimePercent, BigDecimal submissionPercent, BigDecimal avgHours) { }
  public record PerformanceResponse(Long employeeId, String name, String department, boolean active, List<PerformanceWindow> windows) { }
  public record NotificationDto(String id, String type, String severity, String title, String message, Instant createdAt, String link) { }
  public record PageResponse<T>(List<T> items, long total, int page, int size, int totalPages) {
    public static <T> PageResponse<T> from(Page<T> p) { return new PageResponse<>(p.getContent(), p.getTotalElements(), p.getNumber() + 1, p.getSize(), p.getTotalPages()); } }
}
