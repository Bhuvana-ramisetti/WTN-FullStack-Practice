package com.wtn.marks.service;

import com.wtn.marks.client.CourseClient;
import com.wtn.marks.client.StudentClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class MarksIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(MarksIntegrationService.class);

    private final StudentClient studentClient;
    private final CourseClient courseClient;

    public MarksIntegrationService(StudentClient studentClient, CourseClient courseClient) {
        this.studentClient = studentClient;
        this.courseClient = courseClient;
    }

    @CircuitBreaker(name = "studentService", fallbackMethod = "studentNameFallback")
    public String fetchStudentName(Long studentId) {
        Map<String, Object> student = studentClient.getStudentById(studentId);
        return student != null && student.get("name") != null
                ? student.get("name").toString()
                : "Student #" + studentId;
    }

    public String studentNameFallback(Long studentId, Throwable throwable) {
        log.warn("Circuit Breaker fallback triggered for student-service on studentId={}: {}",
                studentId, throwable.getMessage());
        return "Student #" + studentId;
    }

    @CircuitBreaker(name = "courseService", fallbackMethod = "courseNameFallback")
    public String fetchCourseName(Long courseId) {
        Map<String, Object> course = courseClient.getCourseById(courseId);
        return course != null && course.get("courseName") != null
                ? course.get("courseName").toString()
                : "Course #" + courseId;
    }

    public String courseNameFallback(Long courseId, Throwable throwable) {
        log.warn("Circuit Breaker fallback triggered for course-service on courseId={}: {}",
                courseId, throwable.getMessage());
        return "Course #" + courseId;
    }
}
