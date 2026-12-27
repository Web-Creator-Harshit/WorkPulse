package com.workpulse.controller;
import com.workpulse.dto.Dtos.*; import com.workpulse.security.AuthUser; import com.workpulse.service.AuthService; import com.workpulse.service.SignupService; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*;
/** Sign-up only files a REQUEST (no account, no token). An admin must approve it before the user can sign in. */
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
  private final AuthService auth; private final SignupService signups;
  @PostMapping("/login") public LoginResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }
  @PostMapping("/signup") @ResponseStatus(HttpStatus.ACCEPTED) public MessageResponse signup(@Valid @RequestBody SignupRequest r) { return signups.request(r); }
  /** Revokes every token issued so far for the caller (server-side logout). The client also discards its copy. */
  @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
  public void logout(@AuthenticationPrincipal AuthUser me) { auth.logout(me); }
}
