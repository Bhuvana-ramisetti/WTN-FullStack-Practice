package com.wtn.course.service;

import com.wtn.course.client.StudentClient;
import com.wtn.course.exception.ResourceNotFoundException;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class StudentVerificationService {

    private static final Logger log = LoggerFactory.getLogger(StudentVerificationService.class);

    private final StudentClient studentClient;

    public StudentVerificationService(StudentClient studentClient) {
        this.studentClient = studentClient;
    }

    @CircuitBreaker(name = "studentService", fallbackMethod = "studentFallback")
    public String fetchStudentName(Long studentId) {
        try {
            Map<String, Object> student = studentClient.getStudentById(studentId);
            return student != null && student.get("name") != null
                    ? student.get("name").toString()
                    : "Student #" + studentId;
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Student not found with id: " + studentId);
        }
    }

    public Long fetchStudentIdByEmail(String email) {
        try {
            Map<String, Object> student = studentClient.getStudentByEmail(email);
            if (student == null || student.get("id") == null) {
                throw new ResourceNotFoundException("Student not found with email: " + email);
            }
            return Long.valueOf(student.get("id").toString());
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Student not found with email: " + email);
        }
    }

    public String studentFallback(Long studentId, Throwable throwable) {
        if (throwable instanceof ResourceNotFoundException notFound) {
            throw notFound;
        }
        log.warn("Circuit Breaker fallback triggered for student-service on studentId={}: {}",
                studentId, throwable.getMessage());
        return "Student #" + studentId + " (Verified via Fallback)";
    }
}
