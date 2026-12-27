package com.workpulse.controller;
import com.workpulse.dto.Dtos.*; import com.workpulse.service.*; import lombok.RequiredArgsConstructor; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*; import java.util.List;
/** Phase 3 (admin only): analytics dashboard, employee performance snapshot, notification centre. */
@RestController @RequestMapping("/api/admin") @PreAuthorize("hasRole('ADMIN')") @RequiredArgsConstructor
public class AdminInsightsController {
  private final AnalyticsService analytics; private final NotificationService notifications;
  @GetMapping("/analytics") public AnalyticsResponse analytics(@RequestParam(defaultValue = "30") int days) { return analytics.overview(days); }
  @GetMapping("/employees/{id}/performance") public PerformanceResponse performance(@PathVariable Long id) { return analytics.performance(id); }
  @GetMapping("/notifications") public List<NotificationDto> notifications() { return notifications.list(); }
}
