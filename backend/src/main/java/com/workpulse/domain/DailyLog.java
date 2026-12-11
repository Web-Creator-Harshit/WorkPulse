package com.workpulse.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "daily_logs", uniqueConstraints = @UniqueConstraint(name = "uq_daily_logs_user_date", columnNames = {"user_id", "log_date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id")
  private User user;

  @Column(name = "log_date", nullable = false)
  private LocalDate logDate;

  @Column(name = "work_summary", nullable = false)
  private String workSummary;

  @Column(name = "total_hours", nullable = false)
  private BigDecimal totalHours;

  private String challenges;

  @Column(name = "next_day_plan")
  private String nextDayPlan;

  private String remarks;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private LogStatus status;

  @Builder.Default
  @Column(nullable = false)
  private boolean active = true; // soft delete flag

  @Builder.Default
  @Enumerated(EnumType.STRING)
  @Column(name = "review_status", nullable = false)
  private ReviewStatus reviewStatus = ReviewStatus.PENDING;

  @Column(name = "review_reason")
  private String reviewReason;

  @Column(name = "reviewed_by")
  private Long reviewedBy;

  @Column(name = "reviewed_at")
  private Instant reviewedAt;

  @Column(name = "submitted_at", nullable = false)
  private Instant submittedAt;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private Instant updatedAt;

  @Builder.Default
  @OneToMany(mappedBy = "dailyLog", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("id")
  private List<Task> tasks = new ArrayList<>();
}
