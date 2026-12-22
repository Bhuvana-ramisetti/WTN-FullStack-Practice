package com.wtn.course.controller;

import com.wtn.course.dto.AssignCourseRequest;
import com.wtn.course.dto.CourseRequest;
import com.wtn.course.dto.CourseResponse;
import com.wtn.course.dto.StudentCourseResponse;
import com.wtn.course.entity.StudentEventLog;
import com.wtn.course.service.CourseService;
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
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
@Tag(name = "Course Management", description = "Course CRUD, Student Course Assignment & Kafka Event Audit APIs")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    private void requireFaculty(String role) {
        if (!"FACULTY".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only faculty can perform this operation"
            );
        }
    }

    @PostMapping
    @Operation(summary = "Add a new course")
    public ResponseEntity<CourseResponse> createCourse(
            @RequestHeader("X-Auth-Role") String role,
            @Valid @RequestBody CourseRequest request) {
        requireFaculty(role);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(courseService.createCourse(request));
    }

    @GetMapping
    @Operation(summary = "Get all courses with pagination, sorting, and optional search/department filter")
    public ResponseEntity<Page<CourseResponse>> getAllCourses(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        return ResponseEntity.ok(courseService.getAllCourses(search, department, pageable));
    }

    @GetMapping("/faculty/me")
    @Operation(summary = "Get courses assigned to the logged-in faculty")
    public ResponseEntity<List<CourseResponse>> getMyCourses(
            @RequestHeader("X-Auth-Role") String role,
            @RequestHeader("X-Auth-User-Id") Long facultyUserId) {
        requireFaculty(role);
        return ResponseEntity.ok(courseService.getCoursesForFaculty(facultyUserId));
    }
    @GetMapping("/{id}")
    @Operation(summary = "Get course by ID")
    public ResponseEntity<CourseResponse> getCourseById(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getCourseById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update course by ID")
    public ResponseEntity<CourseResponse> updateCourse(
            @PathVariable Long id,
            @RequestHeader("X-Auth-Role") String role,
            @Valid @RequestBody CourseRequest request) {
        requireFaculty(role);
        return ResponseEntity.ok(courseService.updateCourse(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete course by ID")
    public ResponseEntity<Map<String, String>> deleteCourse(
            @PathVariable Long id,
            @RequestHeader("X-Auth-Role") String role) {
        requireFaculty(role);
        courseService.deleteCourse(id);
        return ResponseEntity.ok(Map.of(
                "message", "Course deleted successfully with id: " + id
        ));
    }

    @PostMapping("/assign")
    @Operation(summary = "Assign a course to a student")
    public ResponseEntity<StudentCourseResponse> assignCourse(
            @RequestHeader("X-Auth-Role") String role,
            @Valid @RequestBody AssignCourseRequest request) {
        requireFaculty(role);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(courseService.assignCourseToStudent(request));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Get all courses assigned to a student")
    public ResponseEntity<List<StudentCourseResponse>> getCoursesForStudent(
            @PathVariable Long studentId) {
        return ResponseEntity.ok(courseService.getCoursesForStudent(studentId));
    }

    @DeleteMapping("/assign/{studentId}/{courseId}")
    @Operation(summary = "Unassign a course from a student")
    public ResponseEntity<Map<String, String>> unassignCourse(
            @PathVariable Long studentId,
            @PathVariable Long courseId,
            @RequestHeader("X-Auth-Role") String role) {
        requireFaculty(role);
        courseService.unassignCourseFromStudent(studentId, courseId);
        return ResponseEntity.ok(Map.of(
                "message", "Course unassigned successfully"
        ));
    }

    @GetMapping("/count")
    @Operation(summary = "Get total number of courses")
    public ResponseEntity<Map<String, Long>> getCoursesCount() {
        return ResponseEntity.ok(Map.of(
                "count", courseService.getCoursesCount()
        ));
    }

    @GetMapping("/events")
    @Operation(summary = "Get recent student registration Kafka events consumed by course-service")
    public ResponseEntity<List<StudentEventLog>> getRecentKafkaEvents() {
        return ResponseEntity.ok(courseService.getRecentKafkaEvents());
    }
}