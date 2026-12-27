package com.workpulse.repository;
import com.workpulse.domain.*; import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface RegistrationRequestRepository extends JpaRepository<RegistrationRequest, Long> {
  Optional<RegistrationRequest> findFirstByEmailIgnoreCaseOrderByIdDesc(String email);
  boolean existsByEmailIgnoreCaseAndStatus(String email, RegStatus status);
  long countByStatus(RegStatus status);
  Page<RegistrationRequest> findByStatus(RegStatus status, Pageable pageable);
}
