package com.workpulse.domain;
import jakarta.persistence.*; import lombok.*; import org.hibernate.annotations.CreationTimestamp; import java.time.Instant;
@Entity @Table(name = "registration_requests") @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RegistrationRequest {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @Column(nullable = false) private String name;
  @Column(nullable = false) private String email;
  @Column(nullable = false) private String password;   // BCrypt hash only
  @Enumerated(EnumType.STRING) @Column(name = "job_role", nullable = false) private JobRole jobRole;
  @Builder.Default @Enumerated(EnumType.STRING) @Column(nullable = false) private RegStatus status = RegStatus.PENDING;
  @Column(name = "review_reason") private String reviewReason;
  @Column(name = "reviewed_by") private Long reviewedBy;
  @Column(name = "reviewed_at") private Instant reviewedAt;
  @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
