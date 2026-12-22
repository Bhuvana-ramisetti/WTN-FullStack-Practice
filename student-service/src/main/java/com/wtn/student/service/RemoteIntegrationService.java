package com.wtn.student.service;

import com.wtn.student.client.CourseClient;
import com.wtn.student.client.MarksClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RemoteIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(RemoteIntegrationService.class);

    private final CourseClient courseClient;
    private final MarksClient marksClient;

    public RemoteIntegrationService(CourseClient courseClient, MarksClient marksClient) {
        this.courseClient = courseClient;
        this.marksClient = marksClient;
    }

    @CircuitBreaker(name = "courseService", fallbackMethod = "courseCountFallback")
    public Map<String, Object> getCourseCountSafe() {
        Map<String, Long> result = courseClient.getCoursesCount();
        Map<String, Object> response = new HashMap<>();
        response.put("count", result.getOrDefault("count", 0L));
        response.put("available", true);
        return response;
    }

    public Map<String, Object> courseCountFallback(Throwable throwable) {
        log.warn("Circuit Breaker fallback triggered for course-service count: {}", throwable.getMessage());
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("count", 0L);
        fallback.put("available", false);
        return fallback;
    }

    @CircuitBreaker(name = "courseService", fallbackMethod = "studentCoursesFallback")
    public List<Map<String, Object>> getStudentCoursesSafe(Long studentId) {
        return courseClient.getCoursesForStudent(studentId);
    }

    public List<Map<String, Object>> studentCoursesFallback(Long studentId, Throwable throwable) {
        log.warn("Circuit Breaker fallback triggered for student {} courses: {}", studentId, throwable.getMessage());
        return Collections.emptyList();
    }

    @CircuitBreaker(name = "marksService", fallbackMethod = "overallMarksFallback")
    public Map<String, Object> getOverallMarksSummarySafe() {
        Map<String, Object> result = marksClient.getOverallMarksSummary();
        result.put("available", true);
        return result;
    }

    public Map<String, Object> overallMarksFallback(Throwable throwable) {
        log.warn("Circuit Breaker fallback triggered for marks-service summary: {}", throwable.getMessage());
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("available", false);
        return fallback;
    }

    @CircuitBreaker(name = "marksService", fallbackMethod = "studentMarksFallback")
    public Map<String, Object> getStudentMarksSummarySafe(Long studentId) {
        return marksClient.getStudentMarksSummary(studentId);
    }

    public Map<String, Object> studentMarksFallback(Long studentId, Throwable throwable) {
        log.warn("Circuit Breaker fallback triggered for student {} marks: {}", studentId, throwable.getMessage());
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("studentId", studentId);
        fallback.put("totalMarks", 0.0);
        fallback.put("averageMarks", 0.0);
        fallback.put("overallStatus", "UNAVAILABLE");
        fallback.put("records", Collections.emptyList());
        return fallback;
    }
}
