package com.workpulse.service;
import com.workpulse.dto.Dtos.*; import org.apache.poi.ss.usermodel.*; import org.apache.poi.xssf.usermodel.XSSFWorkbook; import org.springframework.stereotype.Component;
import java.io.*;
@Component
public class ExcelExporter {
  private static final String[] HEADS = {"Employee", "Department", "Working days", "Submitted", "Late", "Missing", "Total hours", "Avg hours"};
  public byte[] build(ReportResponse rep) {
    try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet sh = wb.createSheet("Report"); org.apache.poi.ss.usermodel.Font f = wb.createFont(); f.setBold(true); CellStyle st = wb.createCellStyle(); st.setFont(f);
      Row h = sh.createRow(0);
      for (int i = 0; i < HEADS.length; i++) { Cell c = h.createCell(i); c.setCellValue(HEADS[i]); c.setCellStyle(st); sh.setColumnWidth(i, 18 * 256); }   // fixed widths: autoSize needs fonts missing in slim JREs
      int r = 1;
      for (ReportRow x : rep.rows()) { Row row = sh.createRow(r++);
        row.createCell(0).setCellValue(safe(x.employee())); row.createCell(1).setCellValue(safe(x.department()));
        row.createCell(2).setCellValue(x.workingDays()); row.createCell(3).setCellValue(x.submitted()); row.createCell(4).setCellValue(x.late()); row.createCell(5).setCellValue(x.missing());
        row.createCell(6).setCellValue(x.totalHours().doubleValue()); row.createCell(7).setCellValue(x.avgHours().doubleValue()); }
      wb.write(out); return out.toByteArray();
    } catch (IOException e) { throw new UncheckedIOException(e); } }
  /** Spreadsheet formula injection: a cell starting with = + - @ (or tab / CR) would be executed by Excel, so it is forced to plain text. */
  static String safe(String s) { if (s == null) return ""; return !s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0 ? "'" + s : s; }
}
