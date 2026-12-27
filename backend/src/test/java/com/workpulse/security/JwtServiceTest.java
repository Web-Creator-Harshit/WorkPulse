package com.workpulse.security;
import static org.junit.jupiter.api.Assertions.*;
import com.workpulse.domain.*; import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys; import org.junit.jupiter.api.Test; import org.springframework.mock.env.MockEnvironment;
import javax.crypto.SecretKey; import java.nio.charset.StandardCharsets; import java.util.Date;
class JwtServiceTest {
  static final String SECRET = "workpulse-test-only-secret-".repeat(3);
  static final User USER = User.builder().id(7L).role(Role.EMPLOYEE).build();
  JwtService svc() { return new JwtService(SECRET, 60, "workpulse", new MockEnvironment()); }
  @Test void roundTrip_returnsUserIdAndIssuedAt() { JwtService s = svc(); JwtService.Parsed p = s.parse(s.generate(USER)); assertEquals(7L, p.userId()); assertNotNull(p.issuedAt()); }
  @Test void payloadHoldsNoSensitiveData() {
    String payload = new String(java.util.Base64.getUrlDecoder().decode(svc().generate(USER).split("\\.")[1]), StandardCharsets.UTF_8);
    assertTrue(payload.contains("\"sub\":\"7\"")); assertFalse(payload.toLowerCase().contains("password")); assertFalse(payload.toLowerCase().contains("email")); }
  @Test void tamperedToken_isRejected() { JwtService s = svc(); String t = s.generate(USER); String bad = t.substring(0, t.length() - 3) + (t.endsWith("AAA") ? "BBB" : "AAA"); assertThrows(JwtException.class, () -> s.parse(bad)); }
  @Test void unsignedToken_noneAlgorithm_isRejected() { String none = Jwts.builder().issuer("workpulse").subject("7").issuedAt(new Date()).compact(); assertThrows(JwtException.class, () -> svc().parse(none)); }
  @Test void tokenSignedWithAnotherKey_isRejected() {
    SecretKey other = Keys.hmacShaKeyFor("an-entirely-different-secret-key-0123456789abcdef".getBytes(StandardCharsets.UTF_8));
    String t = Jwts.builder().issuer("workpulse").subject("7").issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + 60000)).signWith(other, Jwts.SIG.HS256).compact(); assertThrows(JwtException.class, () -> svc().parse(t)); }
  @Test void expiredToken_isRejected() {
    SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    String t = Jwts.builder().issuer("workpulse").subject("7").issuedAt(new Date(System.currentTimeMillis() - 120000)).expiration(new Date(System.currentTimeMillis() - 60000)).signWith(key, Jwts.SIG.HS256).compact(); assertThrows(JwtException.class, () -> svc().parse(t)); }
  @Test void wrongIssuer_isRejected() {
    SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    String t = Jwts.builder().issuer("someone-else").subject("7").issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + 60000)).signWith(key, Jwts.SIG.HS256).compact(); assertThrows(JwtException.class, () -> svc().parse(t)); }
  @Test void weakOrPlaceholderSecrets_failStartup() {
    assertThrows(IllegalStateException.class, () -> new JwtService("short", 60, "workpulse", new MockEnvironment()));
    assertThrows(IllegalStateException.class, () -> new JwtService("dev-only-secret-change-me-dev-only-0123456789", 60, "workpulse", new MockEnvironment()));
    assertThrows(IllegalStateException.class, () -> new JwtService("<paste-random-48-byte-base64-value-here>", 60, "workpulse", new MockEnvironment())); }
  @Test void missingSecret_failsOutsideDev_butIsGeneratedInDev() {
    assertThrows(IllegalStateException.class, () -> new JwtService("", 60, "workpulse", new MockEnvironment().withProperty("x", "y")));
    MockEnvironment dev = new MockEnvironment(); dev.setActiveProfiles("dev"); JwtService s = new JwtService("", 60, "workpulse", dev); assertEquals(7L, s.parse(s.generate(USER)).userId()); }
  @Test void expiryAboveTwelveHours_failsStartup() { assertThrows(IllegalStateException.class, () -> new JwtService(SECRET, 721, "workpulse", new MockEnvironment())); }
}
