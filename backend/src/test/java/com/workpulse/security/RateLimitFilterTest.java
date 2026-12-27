package com.workpulse.security;
import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper; import com.workpulse.util.RateLimiter; import org.junit.jupiter.api.*; import org.springframework.mock.web.*; import org.springframework.security.core.context.SecurityContextHolder;
class RateLimitFilterTest {
  @AfterEach void tearDown() { SecurityContextHolder.clearContext(); }
  private int call(RateLimitFilter f, String method, String path, String ip) throws Exception {
    MockHttpServletRequest req = new MockHttpServletRequest(method, path); req.setRequestURI(path); req.setRemoteAddr(ip); MockHttpServletResponse res = new MockHttpServletResponse(); f.doFilter(req, res, new MockFilterChain()); return res.getStatus(); }
  @Test void login_isLimitedPerIp_andOtherIpsAreUnaffected() throws Exception {
    RateLimitFilter f = new RateLimitFilter(new RateLimiter(), new ObjectMapper(), true, false);
    for (int i = 0; i < 20; i++) assertEquals(200, call(f, "POST", "/api/auth/login", "10.0.0.1"));
    assertEquals(429, call(f, "POST", "/api/auth/login", "10.0.0.1")); assertEquals(200, call(f, "POST", "/api/auth/login", "10.0.0.2")); }
  @Test void signup_isLimitedToFivePerHourPerIp() throws Exception {
    RateLimitFilter f = new RateLimitFilter(new RateLimiter(), new ObjectMapper(), true, false);
    for (int i = 0; i < 5; i++) assertEquals(200, call(f, "POST", "/api/auth/signup", "10.0.0.9")); assertEquals(429, call(f, "POST", "/api/auth/signup", "10.0.0.9")); assertEquals(200, call(f, "POST", "/api/auth/signup", "10.0.0.10")); }
  @Test void preflightRequests_areNotCounted() throws Exception {
    RateLimitFilter f = new RateLimitFilter(new RateLimiter(), new ObjectMapper(), true, false);
    for (int i = 0; i < 50; i++) assertEquals(200, call(f, "OPTIONS", "/api/auth/login", "10.0.0.3")); }
  @Test void disabledFilter_neverLimits() throws Exception {
    RateLimitFilter f = new RateLimitFilter(new RateLimiter(), new ObjectMapper(), false, false);
    for (int i = 0; i < 40; i++) assertEquals(200, call(f, "POST", "/api/auth/login", "10.0.0.4")); }
  @Test void rejectedResponse_hasRetryAfterAndJsonBody() throws Exception {
    RateLimitFilter f = new RateLimitFilter(new RateLimiter(), new ObjectMapper(), true, false);
    for (int i = 0; i < 20; i++) call(f, "POST", "/api/auth/login", "10.0.0.5");
    MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login"); req.setRequestURI("/api/auth/login"); req.setRemoteAddr("10.0.0.5"); MockHttpServletResponse res = new MockHttpServletResponse(); f.doFilter(req, res, new MockFilterChain());
    assertEquals(429, res.getStatus()); assertNotNull(res.getHeader("Retry-After")); assertTrue(res.getContentAsString().contains("Too many requests")); }
}
