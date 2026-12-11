package com.workpulse.controller;
import com.workpulse.dto.Dtos.*; import com.workpulse.security.AuthUser; import com.workpulse.service.EmployeeService; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor;
import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/employees") @PreAuthorize("hasRole('ADMIN')") @RequiredArgsConstructor
public class AdminEmployeeController {
  private final EmployeeService svc;
  @GetMapping public PageResponse<UserInfo> list(@RequestParam(required = false) String search, @RequestParam(required = false) Long departmentId, @RequestParam(required = false) Boolean active,
      @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) { return svc.list(search, departmentId, active, page, size); }
  @PostMapping @ResponseStatus(HttpStatus.CREATED) public UserInfo create(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody EmployeeRequest r) { return svc.create(me, r); }
  @PutMapping("/{id}") public UserInfo update(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody EmployeeRequest r) { return svc.update(me, id, r); }
  @PutMapping("/{id}/deactivate") @ResponseStatus(HttpStatus.NO_CONTENT) public void deactivate(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { svc.setActive(me, id, false); }
  @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void remove(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { svc.setActive(me, id, false); }   // soft delete (SRS 4.5)
  @PutMapping("/{id}/activate") @ResponseStatus(HttpStatus.NO_CONTENT) public void activate(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { svc.setActive(me, id, true); }
  @PutMapping("/{id}/reset-password") public TemporaryPasswordResponse reset(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody(required = false) ResetPasswordRequest r) { return svc.resetPassword(me, id, r); }
}
