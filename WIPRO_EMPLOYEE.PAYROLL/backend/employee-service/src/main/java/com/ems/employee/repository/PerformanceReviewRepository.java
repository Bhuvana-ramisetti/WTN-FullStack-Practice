package com.ems.employee.repository;

import com.ems.employee.entity.PerformanceReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PerformanceReviewRepository extends JpaRepository<PerformanceReview, Long> {
    List<PerformanceReview> findByEmployeeIdOrderByReviewYearDescReviewMonthDesc(Long employeeId);
    List<PerformanceReview> findByDepartmentIdOrderByReviewYearDescReviewMonthDesc(Long departmentId);
    List<PerformanceReview> findByReviewYearOrderByReviewMonthDesc(Integer year);
    List<PerformanceReview> findByReviewYearAndReviewMonth(Integer year, Integer month);
    List<PerformanceReview> findAllByOrderByReviewYearDescReviewMonthDesc();
}
