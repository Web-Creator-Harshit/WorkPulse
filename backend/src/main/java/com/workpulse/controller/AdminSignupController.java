package com.workpulse.controller;
import com.workpulse.domain.RegStatus; import com.workpulse.dto.Dtos.*; import com.workpulse.security.AuthUser; import com.workpulse.service.SignupService; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/signup-requests") @PreAuthorize("hasRole('ADMIN')") @RequiredArgsConstructor
public class AdminSignupController {
  private final SignupService svc;
  @GetMapping public PageResponse<SignupRequestInfo> list(@RequestParam(required = false) RegStatus status, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) { return svc.list(status, page, size); }
  @PutMapping("/{id}/approve") public SignupRequestInfo approve(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody(required = false) ApproveSignupRequest r) { return svc.approve(me, id, r == null ? null : r.departmentId()); }
  @PutMapping("/{id}/reject") public SignupRequestInfo reject(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody(required = false) RejectSignupRequest r) { return svc.reject(me, id, r == null ? null : r.reason()); }
}
