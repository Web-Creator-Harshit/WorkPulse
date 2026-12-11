package com.workpulse.util;
import org.springframework.data.domain.*;
public final class PageUtil {
  private PageUtil() { }
  /** API pages are 1-based; size is capped at 100. */
  public static Pageable of(int page, int size, Sort sort) { return PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), 100), sort); }
}
