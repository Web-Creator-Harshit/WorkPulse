package com.workpulse.service;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.ArgumentMatchers.*; import static org.mockito.Mockito.*;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.exception.ApiException; import com.workpulse.repository.UserRepository; import com.workpulse.security.JwtService; import com.workpulse.util.LoginRateLimiter;
import org.junit.jupiter.api.*; import org.junit.jupiter.api.extension.ExtendWith; import org.mockito.*; import org.mockito.junit.jupiter.*; import org.mockito.quality.Strictness; import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.test.util.ReflectionTestUtils;
@ExtendWith(MockitoExtension.class) @MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {
    @Mock UserRepository users; @Mock PasswordEncoder encoder; @Mock JwtService jwt; @Mock AuditService audit; @Mock LoginRateLimiter limiter; AuthService svc;
    @BeforeEach void setUp() { svc = new AuthService(users, encoder, jwt, audit, limiter); ReflectionTestUtils.setField(svc, "signupEnabled", true); ReflectionTestUtils.setField(svc, "allowedDomain", "");
        when(encoder.encode("Pass@1234")).thenReturn("HASH"); when(users.save(any(User.class))).thenAnswer(i -> { User u = i.getArgument(0); u.setId(5L); return u; }); }
    @Test void register_createsEmployee_withHashedPassword_andLowercaseEmail() {
        UserInfo r = svc.register(new RegisterRequest("Riya", "Riya@X.com", "Pass@1234")); assertEquals("EMPLOYEE", r.role());
        ArgumentCaptor<User> c = ArgumentCaptor.forClass(User.class); verify(users).save(c.capture()); assertEquals("HASH", c.getValue().getPassword()); assertEquals("riya@x.com", c.getValue().getEmail()); assertEquals(Role.EMPLOYEE, c.getValue().getRole());
        verify(audit).log(eq(5L), eq("USER_REGISTERED"), eq("USER"), eq(5L), anyString()); }
    @Test void register_duplicateEmail_is409() { when(users.existsByEmailIgnoreCase("riya@x.com")).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> svc.register(new RegisterRequest("Riya", "riya@x.com", "Pass@1234"))).getStatus()); verify(users, never()).save(any()); }
    @Test void register_whenDisabled_is403() { ReflectionTestUtils.setField(svc, "signupEnabled", false);
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ApiException.class, () -> svc.register(new RegisterRequest("Riya", "riya@x.com", "Pass@1234"))).getStatus()); }
    @Test void register_domainRestriction_blocksOtherDomains_allowsMatching() { ReflectionTestUtils.setField(svc, "allowedDomain", "company.com");
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class, () -> svc.register(new RegisterRequest("Riya", "riya@gmail.com", "Pass@1234"))).getStatus());
        assertEquals("riya@company.com", svc.register(new RegisterRequest("Riya", "Riya@Company.com", "Pass@1234")).email()); }
}
