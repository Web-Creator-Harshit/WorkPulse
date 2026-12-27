package com.workpulse.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.Instant;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(nullable = false)
  private String password; // BCrypt hash only

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role role;

  @Enumerated(EnumType.STRING)
  @Column(name = "job_role", length = 40)
  private JobRole jobRole;   // label chosen at sign-up; not a permission

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "department_id")
  private Department department;

  @Builder.Default
  @Column(nullable = false)
  private boolean active = true; // soft delete flag

  /** True after an admin creates / resets the account: every endpoint except profile / change-password is blocked until the user sets their own password. */
  @Builder.Default
  @Column(name = "must_change_password", nullable = false)
  private boolean mustChangePassword = false;

  /** JWTs issued before this instant are rejected (server-side logout / revocation). */
  @Column(name = "tokens_valid_after")
  private Instant tokensValidAfter;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private Instant updatedAt;
}
