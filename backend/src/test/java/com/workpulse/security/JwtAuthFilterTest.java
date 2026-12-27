package com.workpulse.security;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
import com.fasterxml.jackson.databind.ObjectMapper; import com.workpulse.domain.*; import com.workpulse.repository.UserRepository;
import org.junit.jupiter.api.*; import org.springframework.mock.env.MockEnvironment; import org.springframework.mock.web.*; import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant; import java.util.Optional;
class JwtAuthFilterTest {
  JwtService jwt = new JwtService("k8Jd93LmQp0Zx7VbN2sRtYw5UeHg1AoC4iFq6MnBvXzPd3Ls", 60, "workpulse", new MockEnvironment()); UserRepository users = mock(UserRepository.class);
  JwtAuthFilter filter = new JwtAuthFilter(jwt, users, new ObjectMapper()); User u = User.builder().id(1L).name("A").email("a@x.com").role(Role.EMPLOYEE).active(true).build();
  @BeforeEach void setUp() { SecurityContextHolder.clearContext(); when(users.findById(1L)).thenReturn(Optional.of(u)); }
  @AfterEach void tearDown() { SecurityContextHolder.clearContext(); }
  private MockHttpServletResponse call(String method, String path, String token) throws Exception {
    MockHttpServletRequest req = new MockHttpServletRequest(method, path); req.setRequestURI(path); if (token != null) req.addHeader("Authorization", "Bearer " + token);
    MockHttpServletResponse res = new MockHttpServletResponse(); filter.doFilter(req, res, new MockFilterChain()); return res; }
  @Test void validToken_authenticates_withRoleFromDatabase() throws Exception {
    call("GET", "/api/employee/logs", jwt.generate(u)); var a = SecurityContextHolder.getContext().getAuthentication();
    assertEquals(1L, ((AuthUser) a.getPrincipal()).id()); assertEquals("ROLE_EMPLOYEE", a.getAuthorities().iterator().next().getAuthority()); }
  @Test void missingOrGarbageToken_staysAnonymous() throws Exception { call("GET", "/api/employee/logs", null); assertNull(SecurityContextHolder.getContext().getAuthentication()); call("GET", "/api/employee/logs", "not.a.jwt"); assertNull(SecurityContextHolder.getContext().getAuthentication()); }
  @Test void inactiveUser_isNotAuthenticated() throws Exception { u.setActive(false); call("GET", "/api/employee/logs", jwt.generate(u)); assertNull(SecurityContextHolder.getContext().getAuthentication()); }
  @Test void tokenIssuedBeforeRevocation_isRejected() throws Exception { String t = jwt.generate(u); u.setTokensValidAfter(Instant.now().plusSeconds(5)); call("GET", "/api/employee/logs", t); assertNull(SecurityContextHolder.getContext().getAuthentication()); }
  @Test void pendingPasswordChange_blocksEverythingExceptProfileAndPassword() throws Exception {
    u.setMustChangePassword(true); String t = jwt.generate(u);
    MockHttpServletResponse blocked = call("GET", "/api/employee/logs", t); assertEquals(403, blocked.getStatus()); assertTrue(blocked.getContentAsString().contains("PASSWORD_CHANGE_REQUIRED"));
    SecurityContextHolder.clearContext(); assertEquals(200, call("PUT", "/api/employee/password", t).getStatus());
    SecurityContextHolder.clearContext(); assertEquals(200, call("GET", "/api/employee/profile", t).getStatus()); }
}
