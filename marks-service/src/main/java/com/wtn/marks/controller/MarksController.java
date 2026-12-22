
package com.wtn.marks.controller;

import com.wtn.marks.dto.MarkRequest;
import com.wtn.marks.dto.MarkResponse;
import com.wtn.marks.dto.StudentMarksSummary;
import com.wtn.marks.entity.StudentEventLog;
import com.wtn.marks.service.MarksService;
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
@RequestMapping("/api/marks")
@Tag(name = "Marks Management", description = "Marks Entry, Updates, Total/Average Calculation, Grade & Pass/Fail Status APIs")
public class MarksController {

    private final MarksService marksService;

    public MarksController(MarksService marksService) {
        this.marksService = marksService;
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
    @Operation(summary = "Add marks for a student and course")
    public ResponseEntity<MarkResponse> addMark(
            @RequestHeader("X-Auth-Role") String role,
            @Valid @RequestBody MarkRequest request) {
        requireFaculty(role);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(marksService.addMark(request));
    }

    @GetMapping
    @Operation(summary = "View marks with pagination, sorting, and optional filters")
    public ResponseEntity<Page<MarkResponse>> getAllMarks(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        return ResponseEntity.ok(
                marksService.getAllMarks(studentId, courseId, status, pageable)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get mark record by ID")
    public ResponseEntity<MarkResponse> getMarkById(@PathVariable Long id) {
        return ResponseEntity.ok(marksService.getMarkById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update marks by ID")
    public ResponseEntity<MarkResponse> updateMark(
            @PathVariable Long id,
            @RequestHeader("X-Auth-Role") String role,
            @Valid @RequestBody MarkRequest request) {
        requireFaculty(role);
        return ResponseEntity.ok(marksService.updateMark(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete mark record by ID")
    public ResponseEntity<Map<String, String>> deleteMark(
            @PathVariable Long id,
            @RequestHeader("X-Auth-Role") String role) {
        requireFaculty(role);
        marksService.deleteMark(id);

        return ResponseEntity.ok(Map.of(
                "message", "Mark record deleted successfully with id: " + id
        ));
    }

    @GetMapping("/student/{studentId}/summary")
    @Operation(summary = "Calculate student marks summary")
    public ResponseEntity<StudentMarksSummary> getStudentMarksSummary(
            @PathVariable Long studentId) {
        return ResponseEntity.ok(
                marksService.getStudentMarksSummary(studentId)
        );
    }

    @GetMapping("/summary/overall")
    @Operation(summary = "Get overall marks summary across all students")
    public ResponseEntity<Map<String, Object>> getOverallSummary() {
        return ResponseEntity.ok(marksService.getOverallSummary());
    }

    @GetMapping("/events")
    @Operation(summary = "Get recent student registration Kafka events")
    public ResponseEntity<List<StudentEventLog>> getRecentKafkaEvents() {
        return ResponseEntity.ok(marksService.getRecentKafkaEvents());
    }
}
