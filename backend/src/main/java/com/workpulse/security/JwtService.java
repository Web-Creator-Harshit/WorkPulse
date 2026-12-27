package com.workpulse.security;
import com.workpulse.domain.User; import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys; import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value; import org.springframework.core.env.*; import org.springframework.stereotype.Service;
import javax.crypto.SecretKey; import java.nio.charset.StandardCharsets; import java.security.SecureRandom; import java.time.Instant; import java.time.temporal.ChronoUnit; import java.util.*;
/** HS256 JWTs. Payload: sub (user id), role, iss, jti, iat, exp - nothing sensitive. The secret ONLY comes from the JWT_SECRET environment variable. */
@Service @Slf4j
public class JwtService {
  static final int MAX_EXPIRY_MINUTES = 720;   // 12 hours
  public record Parsed(Long userId, Instant issuedAt) { }
  private final SecretKey key; private final long expirationMinutes; private final String issuer;
  public JwtService(@Value("${app.jwt.secret:}") String secret, @Value("${app.jwt.expiration-minutes:480}") long expirationMinutes, @Value("${app.jwt.issuer:workpulse}") String issuer, Environment env) {
    if (expirationMinutes < 1 || expirationMinutes > MAX_EXPIRY_MINUTES) throw new IllegalStateException("JWT_EXPIRY_MINUTES must be between 1 and " + MAX_EXPIRY_MINUTES + " (12 hours)");
    if (secret == null || secret.isBlank()) {
      if (!env.acceptsProfiles(Profiles.of("dev"))) throw new IllegalStateException("JWT_SECRET is not set. Provide a random value of at least 32 characters via the environment.");
      byte[] rnd = new byte[48]; new SecureRandom().nextBytes(rnd); secret = Base64.getEncoder().encodeToString(rnd);
      log.warn("JWT_SECRET is not set: using a random one-time secret (dev profile only). All sessions end when the server restarts."); }
    else if (isWeak(secret)) throw new IllegalStateException("JWT_SECRET is too weak: use at least 32 random characters (e.g. `openssl rand -base64 48`) and do not use placeholder text.");
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.expirationMinutes = expirationMinutes; this.issuer = issuer; }
  static boolean isWeak(String s) { String l = s.toLowerCase(); return s.length() < 32 || s.startsWith("<") || l.contains("change-me") || l.contains("changeme") || l.contains("your-secret") || s.chars().distinct().count() < 8; }
  public String generate(User u) {
    Instant now = Instant.now();
    return Jwts.builder().issuer(issuer).subject(u.getId().toString()).claim("role", u.getRole().name()).id(UUID.randomUUID().toString())
        .issuedAt(Date.from(now)).expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES))).signWith(key, Jwts.SIG.HS256).compact(); }
  /** Throws JwtException / IllegalArgumentException when the token is unsigned ("none" algorithm), tampered, expired, wrongly signed or from another issuer. */
  public Parsed parse(String token) {
    Jws<Claims> jws = Jwts.parser().verifyWith(key).requireIssuer(issuer).build().parseSignedClaims(token);
    if (!"HS256".equals(jws.getHeader().getAlgorithm())) throw new JwtException("Unexpected signing algorithm");
    Claims c = jws.getPayload(); if (c.getIssuedAt() == null) throw new JwtException("Missing iat");
    return new Parsed(Long.valueOf(c.getSubject()), c.getIssuedAt().toInstant()); }
}
