package com.workpulse.security;
import com.fasterxml.jackson.databind.ObjectMapper; import com.workpulse.exception.ApiError; import com.workpulse.util.RateLimiter;
import jakarta.servlet.FilterChain; import jakarta.servlet.ServletException; import jakarta.servlet.http.*; import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType; import org.springframework.security.core.Authentication; import org.springframework.security.core.context.SecurityContextHolder; import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException; import java.time.Duration; import java.util.List; import java.util.regex.Pattern;
/** Per-endpoint throttling for brute-force / abuse protection. Runs AFTER JwtAuthFilter so authenticated callers are limited per user, anonymous ones per IP. */
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {
  private record Rule(String method, Pattern path, String name, int max, Duration window, boolean byIp) { }
  private static final List<Rule> RULES = List.of(
      new Rule("POST", Pattern.compile("^/api/auth/login$"), "login", 20, Duration.ofMinutes(15), true),   // plus 5 failed attempts / email / 15 min inside AuthService
      new Rule("POST", Pattern.compile("^/api/auth/signup$"), "signup", 5, Duration.ofHours(1), true),
      new Rule("PUT", Pattern.compile("^/api/employee/password$"), "password-change", 5, Duration.ofMinutes(15), false),
      new Rule("PUT", Pattern.compile("^/api/admin/employees/\\d+/reset-password$"), "password-reset", 10, Duration.ofMinutes(15), false),
      new Rule("GET", Pattern.compile("^/api/admin/reports/export$"), "report-export", 10, Duration.ofMinutes(1), false),
      new Rule(null, Pattern.compile("^/api/.*"), "api-global", 300, Duration.ofMinutes(1), false));
  private final RateLimiter limiter; private final ObjectMapper om; private final boolean enabled, trustProxy;
  public RateLimitFilter(RateLimiter limiter, ObjectMapper om, boolean enabled, boolean trustProxy) { this.limiter = limiter; this.om = om; this.enabled = enabled; this.trustProxy = trustProxy; }
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    String method = req.getMethod();
    if (enabled && !"OPTIONS".equals(method)) {
      String path = req.getRequestURI();
      for (Rule r : RULES) {
        if ((r.method() != null && !r.method().equals(method)) || !r.path().matcher(path).matches()) continue;
        String id = r.byIp() ? "ip:" + clientIp(req) : identity(req);
        long retry = limiter.acquire(r.name(), id, r.max(), r.window());
        if (retry > 0) { log.warn("Rate limit '{}' hit by {}", r.name(), id); reject(res, retry); return; } } }
    chain.doFilter(req, res); }
  private String identity(HttpServletRequest req) {
    Authentication a = SecurityContextHolder.getContext().getAuthentication();
    return a != null && a.getPrincipal() instanceof AuthUser u ? "u:" + u.id() : "ip:" + clientIp(req); }
  private String clientIp(HttpServletRequest req) {
    if (trustProxy) { String xff = req.getHeader("X-Forwarded-For"); if (xff != null && !xff.isBlank()) { String first = xff.split(",")[0].trim(); return first.length() > 45 ? first.substring(0, 45) : first; } }
    return req.getRemoteAddr(); }
  private void reject(HttpServletResponse res, long retryAfter) throws IOException {
    res.setStatus(429); res.setHeader("Retry-After", String.valueOf(retryAfter)); res.setContentType(MediaType.APPLICATION_JSON_VALUE);
    om.writeValue(res.getOutputStream(), new ApiError(429, "Too many requests. Please try again in " + retryAfter + " seconds.", List.of())); }
}
