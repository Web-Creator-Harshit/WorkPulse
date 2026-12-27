package com.workpulse.repository;
import com.workpulse.domain.AuditLog; import org.springframework.data.jpa.repository.*; import java.time.Instant; import java.util.*;
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {
  List<AuditLog> findByTimestampAfterAndActionInOrderByTimestampDesc(Instant after, Collection<String> actions);
}
