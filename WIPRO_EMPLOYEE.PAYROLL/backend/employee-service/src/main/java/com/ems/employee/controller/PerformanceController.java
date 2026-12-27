package com.ems.employee.controller;

import com.ems.employee.client.AttendanceClient;
import com.ems.employee.entity.Employee;
import com.ems.employee.entity.PerformanceReview;
import com.ems.employee.repository.EmployeeRepository;
import com.ems.employee.repository.PerformanceReviewRepository;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/performance")
@Tag(name = "Performance Reports", description = "Employee Performance Reviews & Analytics APIs")
public class PerformanceController {

    private final PerformanceReviewRepository reviewRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceClient attendanceClient;

    public PerformanceController(PerformanceReviewRepository reviewRepository,
                                 EmployeeRepository employeeRepository,
                                 AttendanceClient attendanceClient) {
        this.reviewRepository = reviewRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceClient = attendanceClient;
    }

    public static class ReviewRequest {
        @NotNull public Long employeeId;
        public Integer reviewMonth;
        @NotNull public Integer reviewYear;
        public String periodType = "MONTHLY";
        @NotNull @DecimalMin("1.0") @DecimalMax("5.0") public Double rating;
        public Double productivityScore;
        public Double attendanceScore;
        public Double qualityScore;
        public Double teamworkScore;
        public String strengths;
        public String improvements;
        public String feedback;
    }

    @GetMapping
    public ResponseEntity<List<PerformanceReview>> getAll(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long employeeId,
            Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role"));
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;

        List<PerformanceReview> list = reviewRepository.findAllByOrderByReviewYearDescReviewMonthDesc();
        if ("EMPLOYEE".equals(role)) {
            list = list.stream().filter(r -> Objects.equals(r.getEmployeeId(), myEmpId)).toList();
        } else if ("MANAGER".equals(role) && claims.get("departmentId") != null) {
            Long mgrDept = Long.valueOf(String.valueOf(claims.get("departmentId")));
            list = list.stream().filter(r -> Objects.equals(r.getDepartmentId(), mgrDept) || Objects.equals(r.getEmployeeId(), myEmpId)).toList();
            if (employeeId != null) {
                list = list.stream().filter(r -> Objects.equals(r.getEmployeeId(), employeeId)).toList();
            }
        } else if (employeeId != null) {
            list = list.stream().filter(r -> Objects.equals(r.getEmployeeId(), employeeId)).toList();
        }
        if (departmentId != null) {
            list = list.stream().filter(r -> Objects.equals(r.getDepartmentId(), departmentId)).toList();
        }
        if (year != null) {
            list = list.stream().filter(r -> Objects.equals(r.getReviewYear(), year)).toList();
        }
        if (month != null) {
            list = list.stream().filter(r -> Objects.equals(r.getReviewMonth(), month)).toList();
        }
        return ResponseEntity.ok(list);
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<PerformanceReview>> getByEmployee(@PathVariable Long employeeId, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, employeeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employees can only view their own performance reviews");
        }
        return ResponseEntity.ok(reviewRepository.findByEmployeeIdOrderByReviewYearDescReviewMonthDesc(employeeId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<PerformanceReview> create(@Valid @RequestBody ReviewRequest req, Authentication auth) {
        Employee emp = employeeRepository.findById(req.employeeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        Claims claims = (Claims) auth.getCredentials();

        PerformanceReview pr = new PerformanceReview();
        pr.setEmployeeId(emp.getId());
        pr.setEmployeeName(emp.getFullName());
        pr.setEmployeeCode(emp.getEmployeeCode());
        pr.setDepartmentId(emp.getDepartmentId());
        pr.setDepartmentName(emp.getDepartmentName());
        pr.setReviewerId(claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null);
        pr.setReviewerName(String.valueOf(claims.get("fullName")));
        pr.setReviewMonth(req.reviewMonth != null ? req.reviewMonth : LocalDate.now().getMonthValue());
        pr.setReviewYear(req.reviewYear);
        pr.setPeriodType(req.periodType != null ? req.periodType.toUpperCase() : "MONTHLY");
        pr.setRating(req.rating);
        pr.setProductivityScore(req.productivityScore != null ? req.productivityScore : req.rating * 18.5);
        pr.setQualityScore(req.qualityScore != null ? req.qualityScore : req.rating * 18.0);
        pr.setTeamworkScore(req.teamworkScore != null ? req.teamworkScore : req.rating * 19.0);

        Double attScore = req.attendanceScore;
        if (attScore == null) {
            try {
                Map<String, Object> att = attendanceClient.getMonthlySummary(emp.getId(), pr.getReviewMonth(), pr.getReviewYear());
                if (att != null && att.get("attendanceRate") != null) {
                    attScore = Double.valueOf(String.valueOf(att.get("attendanceRate")));
                }
            } catch (Exception ignored) {}
        }
        pr.setAttendanceScore(attScore != null ? attScore : 92.0);
        pr.setStrengths(req.strengths);
        pr.setImprovements(req.improvements);
        pr.setFeedback(req.feedback);
        pr.setStatus("PUBLISHED");
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewRepository.save(pr));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<PerformanceReview> update(@PathVariable Long id, @RequestBody ReviewRequest req) {
        PerformanceReview pr = reviewRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Performance review not found"));
        if (req.rating != null) pr.setRating(req.rating);
        if (req.productivityScore != null) pr.setProductivityScore(req.productivityScore);
        if (req.attendanceScore != null) pr.setAttendanceScore(req.attendanceScore);
        if (req.qualityScore != null) pr.setQualityScore(req.qualityScore);
        if (req.teamworkScore != null) pr.setTeamworkScore(req.teamworkScore);
        if (req.strengths != null) pr.setStrengths(req.strengths);
        if (req.improvements != null) pr.setImprovements(req.improvements);
        if (req.feedback != null) pr.setFeedback(req.feedback);
        return ResponseEntity.ok(reviewRepository.save(pr));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        reviewRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Performance review deleted"));
    }

    @GetMapping("/reports/summary")
    public ResponseEntity<Map<String, Object>> summaryReport(
            @RequestParam(required = false) Integer year) {
        int targetYear = year != null ? year : LocalDate.now().getYear();
        List<PerformanceReview> reviews = reviewRepository.findByReviewYearOrderByReviewMonthDesc(targetYear);
        if (reviews.isEmpty()) reviews = reviewRepository.findAll();

        double avgRating = reviews.stream().mapToDouble(PerformanceReview::getRating).average().orElse(0.0);
        double avgProductivity = reviews.stream().mapToDouble(r -> r.getProductivityScore() == null ? 0 : r.getProductivityScore()).average().orElse(0.0);
        double avgAttendance = reviews.stream().mapToDouble(r -> r.getAttendanceScore() == null ? 0 : r.getAttendanceScore()).average().orElse(0.0);

        Map<String, List<PerformanceReview>> byDept = reviews.stream()
                .collect(Collectors.groupingBy(r -> r.getDepartmentName() != null ? r.getDepartmentName() : "General"));
        List<Map<String, Object>> deptReports = new ArrayList<>();
        byDept.forEach((dept, list) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("department", dept);
            m.put("reviewCount", list.size());
            m.put("avgRating", round2(list.stream().mapToDouble(PerformanceReview::getRating).average().orElse(0)));
            m.put("avgProductivity", round2(list.stream().mapToDouble(r -> r.getProductivityScore() == null ? 0 : r.getProductivityScore()).average().orElse(0)));
            m.put("avgAttendance", round2(list.stream().mapToDouble(r -> r.getAttendanceScore() == null ? 0 : r.getAttendanceScore()).average().orElse(0)));
            deptReports.add(m);
        });

        Map<String, Long> ratingDist = new LinkedHashMap<>();
        ratingDist.put("5 Stars (Outstanding)", reviews.stream().filter(r -> r.getRating() >= 4.5).count());
        ratingDist.put("4 Stars (Exceeds)", reviews.stream().filter(r -> r.getRating() >= 3.5 && r.getRating() < 4.5).count());
        ratingDist.put("3 Stars (Meets)", reviews.stream().filter(r -> r.getRating() >= 2.5 && r.getRating() < 3.5).count());
        ratingDist.put("Below 3 (Needs Focus)", reviews.stream().filter(r -> r.getRating() < 2.5).count());

        List<PerformanceReview> topPerformers = reviews.stream()
                .sorted(Comparator.comparingDouble(PerformanceReview::getRating).reversed())
                .limit(5).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("year", targetYear);
        res.put("totalReviews", reviews.size());
        res.put("avgRating", round2(avgRating));
        res.put("avgProductivity", round2(avgProductivity));
        res.put("avgAttendance", round2(avgAttendance));
        res.put("departmentReports", deptReports);
        res.put("ratingDistribution", ratingDist);
        res.put("topPerformers", topPerformers);
        return ResponseEntity.ok(res);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
