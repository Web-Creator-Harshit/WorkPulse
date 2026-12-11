package com.workpulse.controller;
import com.workpulse.dto.Dtos.*; import com.workpulse.service.AuditQueryService; import lombok.RequiredArgsConstructor; import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*; import java.time.LocalDate;
@RestController @RequestMapping("/api/admin/audit") @PreAuthorize("hasRole('ADMIN')") @RequiredArgsConstructor
public class AuditController {
  private final AuditQueryService svc;
  @GetMapping public PageResponse<AuditDto> list(@RequestParam(required = false) Long userId, @RequestParam(required = false) String action,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) { return svc.list(userId, action, from, to, page, size); }
}
