package com.workpulse.repository;
import com.workpulse.domain.SystemSetting; import org.springframework.data.jpa.repository.JpaRepository;
public interface SystemSettingRepository extends JpaRepository<SystemSetting, String> { }
