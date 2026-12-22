
package com.wtn.student.controller;

import com.wtn.student.dto.StudentRequest;
import com.wtn.student.dto.StudentResponse;
import com.wtn.student.service.DashboardService;
import com.wtn.student.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@Tag(name = "Student Management", description = "CRUD, Search, Pagination, Sorting & Aggregated Student Details APIs")
public class StudentController {

    private final StudentService studentService;
    private final DashboardService dashboardService;

    public StudentController(StudentService studentService, DashboardService dashboardService) {
        this.studentService = studentService;
        this.dashboardService = dashboardService;
    }

    @PostMapping
    @Operation(summary = "Add a new student and publish Kafka registration event")
    public ResponseEntity<StudentResponse> createStudent(@Valid @RequestBody StudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.createStudent(request));
    }

    @GetMapping
    @Operation(summary = "Get all students with pagination, sorting, and optional search/department filter")
    public ResponseEntity<Page<StudentResponse>> getAllStudents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        return ResponseEntity.ok(studentService.getAllStudents(search, department, pageable));
    }

    @GetMapping("/by-email")
    @Operation(summary = "Get student by email")
    public ResponseEntity<StudentResponse> getStudentByEmail(@RequestParam String email) {
        return ResponseEntity.ok(studentService.getStudentByEmail(email));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get student by ID")
    public ResponseEntity<StudentResponse> getStudentById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @GetMapping("/{id}/details")
    @Operation(summary = "Get full student details including enrolled courses and marks via OpenFeign + CircuitBreaker")
    public ResponseEntity<Map<String, Object>> getStudentFullDetails(@PathVariable Long id) {
        return ResponseEntity.ok(dashboardService.getStudentFullDetails(id));
    }

    @GetMapping("/department/{department}")
    @Operation(summary = "Get all students belonging to a department")
    public ResponseEntity<List<StudentResponse>> getStudentsByDepartment(@PathVariable String department) {
        return ResponseEntity.ok(studentService.getStudentsByDepartment(department));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update student details by ID")
    public ResponseEntity<StudentResponse> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentRequest request) {
        return ResponseEntity.ok(studentService.updateStudent(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete student by ID")
    public ResponseEntity<Map<String, String>> deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.ok(
                Map.of("message", "Student deleted successfully with id: " + id)
        );
    }
}
