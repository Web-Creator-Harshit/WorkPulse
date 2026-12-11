package com.workpulse.service;
import com.workpulse.domain.AuditLog; import com.workpulse.repository.AuditLogRepository; import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import java.time.Instant;
@Service @RequiredArgsConstructor
public class AuditService {
  private final AuditLogRepository repo;
  /** Joins the caller's transaction: an action and its audit record commit (or roll back) together. NEVER put secrets in details. */
  public void log(Long userId, String action, String entity, Long entityId, String details) {
    repo.save(AuditLog.builder().userId(userId).action(action).entity(entity).entityId(entityId).timestamp(Instant.now()).details(details).build()); }
}
