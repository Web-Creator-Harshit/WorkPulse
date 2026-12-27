package com.workpulse.util;
import static org.junit.jupiter.api.Assertions.*; import org.junit.jupiter.api.Test;
class SanitizerTest {
  @Test void removesControlZeroWidthAndBidiCharacters_keepsNewlines() { assertEquals("ab\ncd", Sanitizer.text("a\u0000b\n\u202Ec\u200Bd\u0007")); }
  @Test void line_collapsesWhitespace() { assertEquals("Riya Sharma", Sanitizer.line("  Riya \t\n Sharma ")); }
  @Test void optional_blankBecomesNull() { assertNull(Sanitizer.optional("  \u200B ")); assertNull(Sanitizer.optional(null)); assertEquals("x", Sanitizer.optional(" x ")); }
  @Test void markupIsKeptAsText_notExecutedHere() { assertEquals("<b>hi</b>", Sanitizer.text("<b>hi</b>")); }   // escaping happens at render time (React) and in the Excel exporter
}
