package com.workpulse.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id")
  private Long userId;

  @Column(nullable = false)
  private String action;

  private String entity;

  @Column(name = "entity_id")
  private Long entityId;

  @Column(name = "\"timestamp\"", nullable = false)
  private Instant timestamp;

  private String details;
}
