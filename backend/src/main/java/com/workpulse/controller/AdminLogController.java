package com.workpulse.controller;
import com.workpulse.domain.LogStatus; import com.workpulse.domain.ReviewStatus; import com.workpulse.dto.Dtos.*; import com.workpulse.security.AuthUser; import com.workpulse.service.*; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat; import org.springframework.http.HttpStatus; import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*; import java.time.LocalDate; import java.util.List;
@RestController @RequestMapping("/api/admin") @PreAuthorize("hasRole('ADMIN')") @RequiredArgsConstructor
public class AdminLogController {
  private final DailyLogService logs; private final DashboardService dashboard; private final SettingService settings;
  @GetMapping("/logs") public PageResponse<LogResponse> list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(required = false) Long employeeId, @RequestParam(required = false) Long departmentId,
      @RequestParam(required = false) LogStatus status, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) { return logs.adminList(from, to, employeeId, departmentId, status, page, size); }
  @GetMapping("/logs/missing") public List<MissingEmployee> missing(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) { return logs.missing(date); }
  @GetMapping("/logs/{id}") public LogResponse get(@PathVariable Long id) { return logs.adminGet(id); }
  @PutMapping("/logs/{id}") public LogResponse edit(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody LogRequest r) { return logs.adminEdit(me, id, r); }
  @DeleteMapping("/logs/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { logs.adminDelete(me, id); }
  @PutMapping("/logs/{id}/approve") public LogResponse approve(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { return logs.review(me, id, ReviewStatus.APPROVED, null); }
  @PutMapping("/logs/{id}/reject") public LogResponse reject(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody(required = false) RejectRequest r) { return logs.review(me, id, ReviewStatus.REJECTED, r == null ? null : r.reason()); }
  @GetMapping("/dashboard") public DashboardResponse dashboard() { return dashboard.today(); }
  @GetMapping("/settings") public SettingsDto settings() { return settings.get(); }
  @PutMapping("/settings") public SettingsDto saveSettings(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody SettingsDto d) { return settings.update(me, d); }
}
