package com.workpulse.security;
import com.workpulse.domain.User; import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys; import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import javax.crypto.SecretKey; import java.nio.charset.StandardCharsets; import java.time.Instant; import java.time.temporal.ChronoUnit; import java.util.Date;
@Service
public class JwtService {
  @Value("${app.jwt.secret}") private String secret;
  @Value("${app.jwt.expiration-minutes}") private long expirationMinutes;
  private SecretKey key;
  @PostConstruct void init() {
    if (secret == null || secret.length() < 32) throw new IllegalStateException("JWT_SECRET must be set and at least 32 characters long");
    key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); }
  public String generate(User u) {
    Instant now = Instant.now();
    return Jwts.builder().subject(u.getId().toString()).claim("role", u.getRole().name()).issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES))).signWith(key).compact(); }
  /** Throws JwtException if the token is invalid/expired. */
  public Long parseUserId(String token) { return Long.valueOf(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject()); }
}
