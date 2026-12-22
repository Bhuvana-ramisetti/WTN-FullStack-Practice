package com.wtn.student.repository;

import com.wtn.student.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmailIgnoreCase(String email);
    Optional<Student> findByStudentCodeIgnoreCase(String studentCode);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByStudentCodeIgnoreCase(String studentCode);

    @Query("SELECT s FROM Student s WHERE " +
           "LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(s.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(s.department) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(s.studentCode) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    Page<Student> searchStudents(@Param("keyword") String keyword, Pageable pageable);

    Page<Student> findByDepartmentIgnoreCase(String department, Pageable pageable);

    List<Student> findByDepartmentIgnoreCase(String department);

    long countByDepartmentIgnoreCase(String department);

    @Query("SELECT COALESCE(AVG(s.marks), 0.0) FROM Student s")
    Double findAverageMarks();

    long countByMarksGreaterThanEqual(Double threshold);

    long countByMarksLessThan(Double threshold);

    List<Student> findTop5ByOrderByCreatedAtDesc();
}
