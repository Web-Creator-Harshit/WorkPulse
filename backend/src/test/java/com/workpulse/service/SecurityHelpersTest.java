package com.workpulse.service;
import static org.junit.jupiter.api.Assertions.*; import org.junit.jupiter.api.Test; import java.math.BigDecimal;
class SecurityHelpersTest {
  @Test void excelFormulaInjection_isNeutralised() { assertEquals("'=HYPERLINK(\"http://evil\")", ExcelExporter.safe("=HYPERLINK(\"http://evil\")")); assertEquals("'+1", ExcelExporter.safe("+1")); assertEquals("'@SUM(A1)", ExcelExporter.safe("@SUM(A1)")); assertEquals("'-2", ExcelExporter.safe("-2"));
    assertEquals("Riya", ExcelExporter.safe("Riya")); assertEquals("", ExcelExporter.safe(null)); }
  @Test void analyticsPercentages_handleZeroDenominator() { assertEquals(new BigDecimal("0.0"), AnalyticsService.pct(0, 0)); assertEquals(new BigDecimal("66.7"), AnalyticsService.pct(2, 3)); assertEquals(new BigDecimal("7.5"), AnalyticsService.avg(new BigDecimal("15"), 2)); }
}
