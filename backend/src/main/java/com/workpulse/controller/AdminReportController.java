package com.workpulse.controller;
import com.workpulse.dto.Dtos.ReportResponse; import com.workpulse.exception.ApiException; import com.workpulse.security.AuthUser; import com.workpulse.service.*; import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat; import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*; import java.time.LocalDate;
@RestController @RequestMapping("/api/admin/reports") @PreAuthorize("hasRole('ADMIN')") @RequiredArgsConstructor
public class AdminReportController {
  private final ReportService reports; private final ExcelExporter excel; private final PdfExporter pdf; private final AuditService audit;
  @GetMapping("/summary")
  public ReportResponse summary(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long employeeId, @RequestParam(required = false) Long departmentId) { return reports.summary(from, to, employeeId, departmentId); }
  /** Downloaded via Authorization header (no token in URL). */
  @GetMapping("/export")
  public ResponseEntity<byte[]> export(@AuthenticationPrincipal AuthUser me, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long employeeId, @RequestParam(required = false) Long departmentId, @RequestParam(defaultValue = "xlsx") String format) {
    boolean isPdf = "pdf".equalsIgnoreCase(format);
    if (!isPdf && !"xlsx".equalsIgnoreCase(format)) throw ApiException.badRequest("Format must be either xlsx or pdf");
    ReportResponse rep = reports.summary(from, to, employeeId, departmentId); byte[] body = isPdf ? pdf.build(rep) : excel.build(rep);
    audit.log(me.id(), "REPORT_EXPORTED", "REPORT", null, "format=" + format.toLowerCase() + ", " + from + " to " + to);
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=workpulse-report." + (isPdf ? "pdf" : "xlsx"))
        .contentType(MediaType.parseMediaType(isPdf ? "application/pdf" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(body); }
}
