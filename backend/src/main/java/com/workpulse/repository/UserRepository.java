package com.workpulse.repository;
import com.workpulse.domain.*; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param;
import java.time.LocalDate; import java.util.*;
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
  Optional<User> findByEmailIgnoreCase(String email);
  boolean existsByEmailIgnoreCase(String email);
  long countByRoleAndActiveTrue(Role role);
  List<User> findByRoleAndActiveTrue(Role role);
  /** Active employees with no (non-deleted) log on the given date. */
  @Query("select u from User u where u.role = com.workpulse.domain.Role.EMPLOYEE and u.active = true and not exists " +
         "(select 1 from DailyLog l where l.user = u and l.logDate = :date and l.active = true) order by u.name")
  List<User> findMissing(@Param("date") LocalDate date);
}
