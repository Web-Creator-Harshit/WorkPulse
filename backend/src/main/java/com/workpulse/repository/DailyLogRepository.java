package com.workpulse.repository;
import com.workpulse.domain.*; import org.springframework.data.domain.*; import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*; import java.time.LocalDate; import java.util.*;
public interface DailyLogRepository extends JpaRepository<DailyLog, Long>, JpaSpecificationExecutor<DailyLog> {
  Optional<DailyLog> findByUserIdAndLogDate(Long userId, LocalDate date);
  @EntityGraph(attributePaths = {"user"}) List<DailyLog> findByLogDateBetweenAndActiveTrue(LocalDate from, LocalDate to);
  Optional<DailyLog> findByIdAndUserId(Long id, Long userId);
  List<DailyLog> findByUserIdAndLogDateBetweenAndActiveTrue(Long userId, LocalDate from, LocalDate to);
  long countByActiveTrueAndReviewStatus(ReviewStatus status);
  @EntityGraph(attributePaths = {"user"}) List<DailyLog> findByLogDateAndActiveTrue(LocalDate date);
  @Override @EntityGraph(attributePaths = {"user"}) Page<DailyLog> findAll(Specification<DailyLog> spec, Pageable pageable);
}
