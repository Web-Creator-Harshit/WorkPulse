package com.workpulse.util;
import static org.junit.jupiter.api.Assertions.*; import com.workpulse.exception.ApiException; import org.junit.jupiter.api.Test; import org.springframework.http.HttpStatus;
class LoginRateLimiterTest {
  @Test void blocksAfterFiveFailures_andResetUnblocks() {
    LoginRateLimiter l = new LoginRateLimiter();
    for (int i = 0; i < 5; i++) { l.check("a@x.com"); l.failed("a@x.com"); }
    assertEquals(HttpStatus.TOO_MANY_REQUESTS, assertThrows(ApiException.class, () -> l.check("a@x.com")).getStatus());
    l.check("other@x.com");   // other accounts unaffected
    l.reset("a@x.com"); l.check("a@x.com"); }
}
