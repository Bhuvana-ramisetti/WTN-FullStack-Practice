package com.ems.employee.repository;

import com.ems.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmailIgnoreCase(String email);
    Optional<Employee> findByEmployeeCode(String employeeCode);
    boolean existsByEmailIgnoreCase(String email);
    List<Employee> findByDepartmentId(Long departmentId);
    List<Employee> findByManagerId(Long managerId);
    List<Employee> findByStatus(String status);
    List<Employee> findTop5ByOrderByCreatedAtDesc();

    @Query("SELECT e FROM Employee e WHERE " +
           "(:q IS NULL OR :q = '' OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(e.lastName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(e.email) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(e.designation) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "AND (:deptId IS NULL OR e.departmentId = :deptId) " +
           "AND (:status IS NULL OR :status = '' OR UPPER(e.status) = UPPER(:status))")
    List<Employee> search(@Param("q") String q, @Param("deptId") Long deptId, @Param("status") String status);
}
