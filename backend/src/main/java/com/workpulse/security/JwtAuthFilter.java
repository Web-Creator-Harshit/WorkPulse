package com.workpulse.security;
import com.fasterxml.jackson.databind.ObjectMapper; import com.workpulse.domain.User; import com.workpulse.exception.ApiError; import com.workpulse.repository.UserRepository;
import io.jsonwebtoken.JwtException; import jakarta.servlet.*; import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j; import org.springframework.http.MediaType; import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority; import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter; import java.io.IOException; import java.util.List; import java.util.Set;
@Component @RequiredArgsConstructor @Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {
  public static final String PASSWORD_CHANGE_REQUIRED = "PASSWORD_CHANGE_REQUIRED";
  private static final Set<String> ALLOWED_WHILE_PASSWORD_CHANGE_PENDING = Set.of("/api/employee/profile", "/api/employee/password", "/api/auth/logout");
  private final JwtService jwt; private final UserRepository users; private final ObjectMapper om;
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    String h = req.getHeader("Authorization");
    if (h != null && h.startsWith("Bearer ")) {
      try {
        JwtService.Parsed p = jwt.parse(h.substring(7));
        // Identity, role and active flag always come from the DB (never from the token body): deactivation / role change take effect immediately.
        User u = users.findById(p.userId()).filter(User::isActive).orElse(null);
        // Logout, password change / reset and deactivation revoke every token issued before that moment.
        boolean revoked = u != null && u.getTokensValidAfter() != null && p.issuedAt().getEpochSecond() < u.getTokensValidAfter().getEpochSecond();
        if (u != null && !revoked) {
          SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new AuthUser(u.getId(), u.getEmail(), u.getRole()), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name()))));
          if (u.isMustChangePassword() && !"OPTIONS".equals(req.getMethod()) && !ALLOWED_WHILE_PASSWORD_CHANGE_PENDING.contains(req.getRequestURI())) {
            res.setStatus(403); res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            om.writeValue(res.getOutputStream(), new ApiError(403, "You must change your password before continuing.", List.of(PASSWORD_CHANGE_REQUIRED))); return; } }
      } catch (JwtException | IllegalArgumentException e) { log.debug("Rejected JWT: {}", e.getMessage()); }
    }
    chain.doFilter(req, res);
  }
}
