package com.workpulse.service;
import com.workpulse.domain.*; import com.workpulse.dto.Dtos.*; import com.workpulse.repository.*; import com.workpulse.util.PageUtil; import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value; import org.springframework.data.domain.*; import org.springframework.data.jpa.domain.Specification; import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional; import org.springframework.util.StringUtils; import java.time.*; import java.util.*; import java.util.stream.Collectors;
@Service @Transactional(readOnly = true)
public class AuditQueryService {
  private final AuditLogRepository audits; private final UserRepository users; private final ZoneId zone;
  public AuditQueryService(AuditLogRepository audits, UserRepository users, @Value("${app.timezone}") String tz) { this.audits = audits; this.users = users; this.zone = ZoneId.of(tz); }
  public PageResponse<AuditDto> list(Long userId, String action, LocalDate from, LocalDate to, int page, int size) {
    Specification<AuditLog> spec = (r, q, cb) -> {
      List<Predicate> p = new ArrayList<>();
      if (userId != null) p.add(cb.equal(r.get("userId"), userId));
      if (StringUtils.hasText(action)) p.add(cb.equal(r.get("action"), action.trim()));
      if (from != null) p.add(cb.greaterThanOrEqualTo(r.<Instant>get("timestamp"), from.atStartOfDay(zone).toInstant()));
      if (to != null) p.add(cb.lessThan(r.<Instant>get("timestamp"), to.plusDays(1).atStartOfDay(zone).toInstant()));
      return cb.and(p.toArray(new Predicate[0])); };
    Page<AuditLog> pg = audits.findAll(spec, PageUtil.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp")));
    Map<Long, String> names = users.findAllById(pg.getContent().stream().map(AuditLog::getUserId).filter(Objects::nonNull).collect(Collectors.toSet())).stream().collect(Collectors.toMap(User::getId, User::getName));
    return PageResponse.from(pg.map(a -> new AuditDto(a.getId(), a.getUserId(), a.getUserId() == null ? null : names.get(a.getUserId()), a.getAction(), a.getEntity(), a.getEntityId(), a.getTimestamp(), a.getDetails()))); }
}
