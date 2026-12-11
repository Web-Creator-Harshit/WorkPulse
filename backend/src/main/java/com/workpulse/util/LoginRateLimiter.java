package com.workpulse.util;
import com.workpulse.exception.ApiException; import org.springframework.http.HttpStatus; import org.springframework.stereotype.Component;
import java.time.*; import java.util.*; import java.util.concurrent.ConcurrentHashMap;
/** Brute-force protection (FR-AUTH-001): 5 failed logins per email per 15 min. In-memory => per instance; use Redis if you scale out. */
@Component
public class LoginRateLimiter {
  private static final int MAX = 5; private static final Duration WINDOW = Duration.ofMinutes(15);
  private final Map<String, Deque<Instant>> fails = new ConcurrentHashMap<>();
  public void check(String key) {
    Deque<Instant> d = fails.get(key); if (d == null) return;
    synchronized (d) { prune(d); if (d.size() >= MAX) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many failed attempts. Please try again after 15 minutes."); } }
  public void failed(String key) { Deque<Instant> d = fails.computeIfAbsent(key, k -> new ArrayDeque<>()); synchronized (d) { prune(d); d.add(Instant.now()); } }
  public void reset(String key) { fails.remove(key); }
  private void prune(Deque<Instant> d) { Instant cut = Instant.now().minus(WINDOW); while (!d.isEmpty() && d.peekFirst().isBefore(cut)) d.pollFirst(); }
}
