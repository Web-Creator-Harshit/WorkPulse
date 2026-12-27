package com.workpulse.util;
import static org.junit.jupiter.api.Assertions.*; import org.junit.jupiter.api.Test; import java.time.Duration;
class RateLimiterTest {
  @Test void allowsUpToMax_thenReturnsRetryAfter() { RateLimiter l = new RateLimiter(); for (int i = 0; i < 3; i++) assertEquals(0, l.acquire("b", "k", 3, Duration.ofMinutes(1))); assertTrue(l.acquire("b", "k", 3, Duration.ofMinutes(1)) > 0); }
  @Test void bucketsAndKeysAreIndependent() { RateLimiter l = new RateLimiter(); l.acquire("b", "k", 1, Duration.ofMinutes(1)); assertTrue(l.acquire("b", "k", 1, Duration.ofMinutes(1)) > 0); assertEquals(0, l.acquire("b", "other", 1, Duration.ofMinutes(1))); assertEquals(0, l.acquire("c", "k", 1, Duration.ofMinutes(1))); }
  @Test void windowExpires() throws Exception { RateLimiter l = new RateLimiter(); assertEquals(0, l.acquire("b", "k", 1, Duration.ofMillis(50))); assertTrue(l.acquire("b", "k", 1, Duration.ofMillis(50)) > 0); Thread.sleep(80); assertEquals(0, l.acquire("b", "k", 1, Duration.ofMillis(50))); }
}
