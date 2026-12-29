package com.ems.auth.repository;

import com.ems.auth.entity.Role;
import com.ems.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRole(Role role);
    List<User> findByDepartmentId(Long departmentId);
    Optional<User> findByEmployeeId(Long employeeId);
}
