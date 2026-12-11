package com.workpulse.controller;
import com.workpulse.dto.Dtos.*; import com.workpulse.service.AuthService; import jakarta.validation.Valid; import lombok.RequiredArgsConstructor; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
  private final AuthService auth;
  @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public UserInfo register(@Valid @RequestBody RegisterRequest r) { return auth.register(r); }
  @PostMapping("/login") public LoginResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }
}
