package com.workpulse.util;
import org.springframework.stereotype.Component;
import java.time.Duration; import java.util.*; import java.util.concurrent.ConcurrentHashMap; import java.util.concurrent.atomic.AtomicInteger;
/** Sliding-window rate limiter, in-memory (per instance). Redis-ready: only {@link #acquire} would need a different backing store when scaling out. */
@Component
public class RateLimiter {
  private static final class Bucket { final Deque<Long> hits = new ArrayDeque<>(); volatile long lastSeen; }
  private final Map<String, Bucket> buckets = new ConcurrentHashMap<>(); private final AtomicInteger calls = new AtomicInteger();
  /** Returns 0 when the request is allowed (and counts it), otherwise the number of seconds until it may be retried. */
  public long acquire(String name, String id, int max, Duration window) {
    sweepOccasionally();
    long now = System.currentTimeMillis(), w = window.toMillis();
    Bucket b = buckets.computeIfAbsent(name + "|" + id, k -> new Bucket());
    synchronized (b) {
      b.lastSeen = now;
      while (!b.hits.isEmpty() && b.hits.peekFirst() <= now - w) b.hits.pollFirst();
      if (b.hits.size() >= max) return Math.max(1, (b.hits.peekFirst() + w - now + 999) / 1000);
      b.hits.addLast(now); return 0; } }
  private void sweepOccasionally() {   // keeps memory bounded: drop buckets idle for over an hour
    if (calls.incrementAndGet() % 500 != 0) return;
    long cut = System.currentTimeMillis() - Duration.ofHours(1).toMillis();
    buckets.entrySet().removeIf(e -> e.getValue().lastSeen < cut); }
}
