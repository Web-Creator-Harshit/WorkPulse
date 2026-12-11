package com.workpulse.security;
import com.workpulse.repository.UserRepository; import io.jsonwebtoken.JwtException; import jakarta.servlet.*; import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j; import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority; import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter; import java.io.IOException; import java.util.List;
@Component @RequiredArgsConstructor @Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {
  private final JwtService jwt; private final UserRepository users;
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    String h = req.getHeader("Authorization");
    if (h != null && h.startsWith("Bearer ")) {
      try {
        Long id = jwt.parseUserId(h.substring(7));
        // Role + active flag are re-read from DB on every request: deactivation / role change takes effect immediately.
        users.findById(id).filter(u -> u.isActive()).ifPresent(u -> {
          var auth = new UsernamePasswordAuthenticationToken(new AuthUser(u.getId(), u.getEmail(), u.getRole()), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())));
          SecurityContextHolder.getContext().setAuthentication(auth); });
      } catch (JwtException | IllegalArgumentException e) { log.debug("Rejected JWT: {}", e.getMessage()); }
    }
    chain.doFilter(req, res);
  }
}
