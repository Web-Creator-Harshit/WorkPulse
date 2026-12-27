package com.workpulse.controller;
import com.workpulse.dto.Dtos.DepartmentDto; import com.workpulse.repository.DepartmentRepository; import lombok.RequiredArgsConstructor; import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*; import java.util.List;
@RestController @RequestMapping("/api/departments") @RequiredArgsConstructor
public class DepartmentController {
  private final DepartmentRepository repo;
  @GetMapping @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')") public List<DepartmentDto> list() { return repo.findAll(Sort.by("name")).stream().map(d -> new DepartmentDto(d.getId(), d.getName(), d.getDescription())).toList(); }
}
