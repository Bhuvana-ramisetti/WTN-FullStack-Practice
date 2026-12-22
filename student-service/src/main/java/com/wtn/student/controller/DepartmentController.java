
package com.wtn.student.controller;

import com.wtn.student.dto.DepartmentRequest;
import com.wtn.student.dto.DepartmentResponse;
import com.wtn.student.dto.StudentResponse;
import com.wtn.student.service.DepartmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/departments")
@Tag(name = "Department Management",
     description = "Department CRUD and Department-wise Student Management APIs")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    private boolean isFaculty(String role) {
        return "FACULTY".equalsIgnoreCase(role);
    }

    @PostMapping
    public ResponseEntity<?> createDepartment(
            @RequestHeader("X-Auth-Role") String role,
            @Valid @RequestBody DepartmentRequest request) {

        if (!isFaculty(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Only faculty can create departments"));
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(departmentService.createDepartment(request));
    }

    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> getAllDepartments() {
        return ResponseEntity.ok(departmentService.getAllDepartments());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponse> getDepartmentById(
            @PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getDepartmentById(id));
    }

    @GetMapping("/{id}/students")
    public ResponseEntity<List<StudentResponse>> getStudentsByDepartmentId(
            @PathVariable Long id) {
        return ResponseEntity.ok(departmentService.getStudentsByDepartmentId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateDepartment(
            @RequestHeader("X-Auth-Role") String role,
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequest request) {

        if (!isFaculty(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Only faculty can update department or HOD details"));
        }

        return ResponseEntity.ok(departmentService.updateDepartment(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDepartment(
            @RequestHeader("X-Auth-Role") String role,
            @PathVariable Long id) {

        if (!isFaculty(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Only faculty can delete departments"));
        }

        departmentService.deleteDepartment(id);

        return ResponseEntity.ok(
                Map.of("message", "Department deleted successfully with id: " + id));
    }
}