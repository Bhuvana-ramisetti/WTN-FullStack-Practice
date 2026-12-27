package com.ems.notification.repository;

import com.ems.notification.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findTop100ByOrderByCreatedAtDesc();
    List<ActivityLog> findTop100ByEmployeeIdOrderByCreatedAtDesc(Long employeeId);
    List<ActivityLog> findTop100ByDepartmentIdOrderByCreatedAtDesc(Long departmentId);
    List<ActivityLog> findTop100ByManagerIdOrderByCreatedAtDesc(Long managerId);
}
