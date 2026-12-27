package com.ems.notification.repository;

import com.ems.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipientEmployeeIdOrderByCreatedAtDesc(Long employeeId);
    List<Notification> findByRecipientRoleOrderByCreatedAtDesc(String role);
    List<Notification> findByRecipientEmployeeIdAndReadFalse(Long employeeId);
    long countByRecipientEmployeeIdAndReadFalse(Long employeeId);
    List<Notification> findAllByOrderByCreatedAtDesc();
}
