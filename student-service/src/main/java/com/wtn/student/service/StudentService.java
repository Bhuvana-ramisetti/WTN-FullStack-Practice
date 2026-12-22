
package com.wtn.student.service;

import com.wtn.student.dto.StudentEvent;
import com.wtn.student.dto.StudentRequest;
import com.wtn.student.dto.StudentResponse;
import com.wtn.student.entity.Student;
import com.wtn.student.exception.DuplicateResourceException;
import com.wtn.student.exception.ResourceNotFoundException;
import com.wtn.student.kafka.StudentEventProducer;
import com.wtn.student.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;
    private final StudentEventProducer studentEventProducer;

    public StudentService(StudentRepository studentRepository, StudentEventProducer studentEventProducer) {
        this.studentRepository = studentRepository;
        this.studentEventProducer = studentEventProducer;
    }

    public StudentResponse createStudent(StudentRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("A student with email '" + normalizedEmail + "' already exists.");
        }

        String code = (request.getStudentCode() != null && !request.getStudentCode().isBlank())
                ? request.getStudentCode().trim().toUpperCase()
                : generateStudentCode();

        if (studentRepository.existsByStudentCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A student with Student ID '" + code + "' already exists.");
        }

        Student student = new Student();
        student.setStudentCode(code);
        student.setName(request.getName().trim());
        student.setDepartment(request.getDepartment().trim());
        student.setEmail(normalizedEmail);
        student.setMarks(request.getMarks());
        student.setPhone(request.getPhone());
        student.setStatus(request.getStatus() != null && !request.getStatus().isBlank() ? request.getStatus() : "ACTIVE");

        Student saved = studentRepository.save(student);
        publishEvent("STUDENT_REGISTERED", saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<StudentResponse> getAllStudents(String search, String department, Pageable pageable) {
        Page<Student> page;
        if (search != null && !search.isBlank()) {
            page = studentRepository.searchStudents(search.trim(), pageable);
        } else if (department != null && !department.isBlank()) {
            page = studentRepository.findByDepartmentIgnoreCase(department.trim(), pageable);
        } else {
            page = studentRepository.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudentById(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudentByEmail(String email) {
        Student student = studentRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with email: " + email));
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getStudentsByDepartment(String department) {
        return studentRepository.findByDepartmentIgnoreCase(department.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public StudentResponse updateStudent(Long id, StudentRequest request) {
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        studentRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Email '" + normalizedEmail + "' is already assigned to another student.");
                });

        if (request.getStudentCode() != null && !request.getStudentCode().isBlank()) {
            String code = request.getStudentCode().trim().toUpperCase();
            studentRepository.findByStudentCodeIgnoreCase(code)
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw new DuplicateResourceException("Student ID '" + code + "' is already assigned to another student.");
                    });
            existing.setStudentCode(code);
        }

        existing.setName(request.getName().trim());
        existing.setDepartment(request.getDepartment().trim());
        existing.setEmail(normalizedEmail);
        existing.setMarks(request.getMarks());
        existing.setPhone(request.getPhone());
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            existing.setStatus(request.getStatus());
        }

        Student updated = studentRepository.save(existing);
        publishEvent("STUDENT_UPDATED", updated);
        return toResponse(updated);
    }

    public void deleteStudent(Long id) {
        Student existing = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        studentRepository.delete(existing);
        publishEvent("STUDENT_DELETED", existing);
    }

    public StudentResponse toResponse(Student student) {
        StudentResponse response = new StudentResponse();
        response.setId(student.getId());
        response.setStudentCode(student.getStudentCode());
        response.setName(student.getName());
        response.setDepartment(student.getDepartment());
        response.setEmail(student.getEmail());
        response.setMarks(student.getMarks());
        response.setPhone(student.getPhone());
        response.setStatus(student.getStatus());
        response.setCreatedAt(student.getCreatedAt());
        response.setUpdatedAt(student.getUpdatedAt());
        return response;
    }

    private String generateStudentCode() {
        long count = studentRepository.count() + 1;
        String candidate = "WTN-2026-" + String.format("%03d", count);
        while (studentRepository.existsByStudentCodeIgnoreCase(candidate)) {
            count++;
            candidate = "WTN-2026-" + String.format("%03d", count);
        }
        return candidate;
    }

    private void publishEvent(String eventType, Student student) {
        StudentEvent event = new StudentEvent(
                UUID.randomUUID().toString(),
                eventType,
                student.getId(),
                student.getStudentCode(),
                student.getName(),
                student.getEmail(),
                student.getDepartment(),
                student.getMarks(),
                LocalDateTime.now()
        );
        studentEventProducer.publishStudentEvent(event);
    }
}
