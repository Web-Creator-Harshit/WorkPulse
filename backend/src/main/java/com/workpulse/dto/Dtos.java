package com.workpulse.dto;
import com.workpulse.domain.*; import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page; import java.math.BigDecimal; import java.time.*; import java.util.List;
public final class Dtos {
  private Dtos() { }
  public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) { }
  public record RegisterRequest(@NotBlank @Size(min = 2, max = 100) String name, @NotBlank @Email @Size(max = 150) String email, @NotBlank @Size(min = 8, max = 72) String password) { }
  public record UserInfo(Long id, String name, String email, String role, Long departmentId, String department, boolean active) {
    public static UserInfo from(User u) { return new UserInfo(u.getId(), u.getName(), u.getEmail(), u.getRole().name(),
            u.getDepartment() == null ? null : u.getDepartment().getId(), u.getDepartment() == null ? null : u.getDepartment().getName(), u.isActive()); } }
  public record LoginResponse(String token, UserInfo user) { }
  public record EmployeeRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Email @Size(max = 150) String email, Long departmentId,
                                Role role, @Size(min = 8, max = 72) String password) { }   // password required on create only
  public record ResetPasswordRequest(@Size(min = 8, max = 72) String newPassword) { }
  public record TemporaryPasswordResponse(String temporaryPassword) { }
  public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 8, max = 72) String newPassword) { }
  public record DepartmentDto(Long id, String name, String description) { }
  public record TaskDto(@NotBlank @Size(max = 200) String title, @Size(max = 2000) String description, @NotNull TaskStatus status,
                        @NotNull @DecimalMin("0") @DecimalMax("16") @Digits(integer = 3, fraction = 1) BigDecimal hours) { }
  public record LogRequest(@NotBlank @Size(max = 5000) String workSummary, @NotNull @DecimalMin(value = "0.5", message = "must be at least 0.5") @DecimalMax(value = "16", message = "must be at most 16") @Digits(integer = 3, fraction = 1, message = "only one decimal place allowed") BigDecimal totalHours,
                           @Size(max = 5000) String challenges, @Size(max = 5000) String nextDayPlan, @Size(max = 5000) String remarks, @Valid List<TaskDto> tasks) { }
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
  public record PageResponse<T>(List<T> items, long total, int page, int size, int totalPages) {
    public static <T> PageResponse<T> from(Page<T> p) { return new PageResponse<>(p.getContent(), p.getTotalElements(), p.getNumber() + 1, p.getSize(), p.getTotalPages()); } }
}
