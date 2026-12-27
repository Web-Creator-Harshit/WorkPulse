package com.workpulse.controller;
import com.workpulse.dto.Dtos.*; import com.workpulse.security.AuthUser; import com.workpulse.service.*; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat; import org.springframework.http.HttpStatus; import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*; import java.time.LocalDate;
/** Employee endpoints NEVER take a user id: identity always comes from the JWT principal. */
@RestController @RequestMapping("/api/employee") @RequiredArgsConstructor
public class EmployeeController {
  private final DailyLogService logs; private final AuthService auth;
  @PostMapping("/logs") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('EMPLOYEE')")
  public LogResponse submit(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody LogRequest r) { return logs.submit(me, r); }
  @GetMapping("/logs") @PreAuthorize("hasRole('EMPLOYEE')")
  public PageResponse<LogResponse> history(@AuthenticationPrincipal AuthUser me, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) { return logs.history(me, from, to, page, size); }
  @GetMapping("/logs/today") @PreAuthorize("hasRole('EMPLOYEE')") public LogResponse today(@AuthenticationPrincipal AuthUser me) { return logs.todayOwn(me); }
  @GetMapping("/logs/{id}") @PreAuthorize("hasRole('EMPLOYEE')") public LogResponse get(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { return logs.getOwn(me, id); }
  @PutMapping("/logs/{id}") @PreAuthorize("hasRole('EMPLOYEE')")
  public LogResponse edit(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody LogRequest r) { return logs.editOwn(me, id, r); }
  // Profile endpoints are open to both roles so admins can change their own password too
  @GetMapping("/profile") @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')") public UserInfo profile(@AuthenticationPrincipal AuthUser me) { return auth.profile(me); }
  @PutMapping("/password") @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")   // returns a fresh token: the old one is revoked by the change
  public LoginResponse password(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody ChangePasswordRequest r) { return auth.changePassword(me, r); }
}
