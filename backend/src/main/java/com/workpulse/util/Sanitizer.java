package com.workpulse.util;
import java.text.Normalizer;
/** Input hygiene for user-generated text. Output escaping is done by React (no raw-HTML rendering anywhere) and spreadsheet exports neutralise formulas. */
public final class Sanitizer {
  private Sanitizer() { }
  /** NFC-normalises, drops control / zero-width / bidi-override characters (keeps \n \r \t) and trims. Null stays null. */
  public static String text(String s) {
    if (s == null) return null;
    String n = Normalizer.normalize(s, Normalizer.Form.NFC); StringBuilder sb = new StringBuilder(n.length());
    n.codePoints().filter(Sanitizer::allowed).forEach(sb::appendCodePoint);
    return sb.toString().strip(); }
  /** Single-line plain text (names, titles): like {@link #text} plus collapsed whitespace. */
  public static String line(String s) { String t = text(s); return t == null ? null : t.replaceAll("\\s+", " "); }
  /** Optional free-text fields: blank becomes null. */
  public static String optional(String s) { String t = text(s); return t == null || t.isEmpty() ? null : t; }
  private static boolean allowed(int cp) {
    if (cp == '\n' || cp == '\r' || cp == '\t') return true;
    if (Character.isISOControl(cp)) return false;
    return !((cp >= 0x200B && cp <= 0x200F) || (cp >= 0x202A && cp <= 0x202E) || (cp >= 0x2066 && cp <= 0x2069) || cp == 0xFEFF); }
}
