package com.workpulse.repository;
import com.workpulse.domain.Department; import org.springframework.data.jpa.repository.JpaRepository;
public interface DepartmentRepository extends JpaRepository<Department, Long> { }
