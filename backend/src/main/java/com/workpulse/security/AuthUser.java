package com.workpulse.security;
import com.workpulse.domain.Role;
/** Authenticated principal. The id here (from the verified JWT) is the ONLY source of employee identity. */
public record AuthUser(Long id, String email, Role role) { }
