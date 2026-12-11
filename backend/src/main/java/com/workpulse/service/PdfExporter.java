package com.workpulse.service;
import com.lowagie.text.*; import com.lowagie.text.pdf.*; import com.workpulse.dto.Dtos.*; import org.springframework.stereotype.Component; import java.io.ByteArrayOutputStream;
@Component
public class PdfExporter {
  private static final String[] HEADS = {"Employee", "Department", "Working days", "Submitted", "Late", "Missing", "Total hours", "Avg hours"};
  public byte[] build(ReportResponse rep) {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream(); Document doc = new Document(PageSize.A4.rotate()); PdfWriter.getInstance(doc, out); doc.open();
      com.lowagie.text.Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9), norm = FontFactory.getFont(FontFactory.HELVETICA, 9);
      doc.add(new Paragraph("WorkPulse - Work Log Report: " + rep.from() + " to " + rep.to() + " (working days: " + rep.workingDays() + ")", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
      doc.add(new Paragraph(" "));
      PdfPTable t = new PdfPTable(HEADS.length); t.setWidthPercentage(100);
      for (String h : HEADS) t.addCell(new Phrase(h, bold));
      for (ReportRow x : rep.rows()) { String[] c = {x.employee(), x.department() == null ? "" : x.department(), String.valueOf(x.workingDays()), String.valueOf(x.submitted()), String.valueOf(x.late()), String.valueOf(x.missing()), x.totalHours().toPlainString(), x.avgHours().toPlainString()};
        for (String s : c) t.addCell(new Phrase(s, norm)); }
      doc.add(t); doc.close(); return out.toByteArray();
    } catch (Exception e) { throw new IllegalStateException("PDF generation failed", e); } }
}
