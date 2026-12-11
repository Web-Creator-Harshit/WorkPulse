package com.workpulse.repository;
import com.workpulse.domain.AuditLog; import org.springframework.data.jpa.repository.*;
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> { }
