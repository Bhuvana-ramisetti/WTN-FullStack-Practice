package com.wtn.marks.repository;

import com.wtn.marks.entity.Mark;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MarkRepository extends JpaRepository<Mark, Long> {
    List<Mark> findByStudentId(Long studentId);
    Page<Mark> findByStudentId(Long studentId, Pageable pageable);
    Page<Mark> findByCourseId(Long courseId, Pageable pageable);
    Page<Mark> findByStatusIgnoreCase(String status, Pageable pageable);

    @Query("SELECT COALESCE(AVG(m.percentage), 0.0) FROM Mark m")
    Double findOverallAveragePercentage();

    long countByStatusIgnoreCase(String status);
}
