package com.wtn.course.repository;

import com.wtn.course.entity.CourseMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CourseMaterialRepository extends JpaRepository<CourseMaterial, Long> {

    List<CourseMaterial> findByCourseIdOrderByUploadedAtDesc(Long courseId);

    List<CourseMaterial> findByStudentIdOrderByUploadedAtDesc(Long studentId);
}