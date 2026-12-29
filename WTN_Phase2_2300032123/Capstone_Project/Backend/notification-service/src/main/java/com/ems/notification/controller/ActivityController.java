package com.ems.notification.controller;

import com.ems.notification.entity.ActivityLog;
import com.ems.notification.repository.ActivityLogRepository;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/activities")
@Tag(name = "Activity Logs", description = "Real-time Employee Activity Tracking for Managers & Admins")
public class ActivityController {

    private final ActivityLogRepository repo;

    public ActivityController(ActivityLogRepository repo) {
        this.repo = repo;
    }

    @PostMapping
    public ResponseEntity<ActivityLog> record(@RequestBody Map<String, Object> body) {
        ActivityLog log = new ActivityLog();
        if (body.get("employeeId") != null && !String.valueOf(body.get("employeeId")).isBlank()) {
            log.setEmployeeId(Long.valueOf(String.valueOf(body.get("employeeId"))));
        }
        if (body.get("employeeName") != null) log.setEmployeeName(String.valueOf(body.get("employeeName")));
        if (body.get("employeeCode") != null) log.setEmployeeCode(String.valueOf(body.get("employeeCode")));
        if (body.get("departmentId") != null && !String.valueOf(body.get("departmentId")).isBlank()) {
            log.setDepartmentId(Long.valueOf(String.valueOf(body.get("departmentId"))));
        }
        if (body.get("managerId") != null && !String.valueOf(body.get("managerId")).isBlank()) {
            log.setManagerId(Long.valueOf(String.valueOf(body.get("managerId"))));
        }
        if (body.get("actorRole") != null) log.setActorRole(String.valueOf(body.get("actorRole")));
        log.setActionType(String.valueOf(body.getOrDefault("actionType", "SYSTEM")).toUpperCase());
        log.setSummary(String.valueOf(body.getOrDefault("summary", "Employee activity recorded")));
        if (body.get("details") != null) log.setDetails(String.valueOf(body.get("details")));
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(log));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ActivityLog>> getMy(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : 0L;
        return ResponseEntity.ok(repo.findTop100ByEmployeeIdOrderByCreatedAtDesc(empId));
    }

    @GetMapping("/team")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<ActivityLog>> getTeam(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false, defaultValue = "50") int limit,
            Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        Long myDeptId = claims.get("departmentId") != null ? Long.valueOf(String.valueOf(claims.get("departmentId"))) : null;

        List<ActivityLog> base;
        if ("ADMIN".equals(role)) {
            base = employeeId != null
                    ? repo.findTop100ByEmployeeIdOrderByCreatedAtDesc(employeeId)
                    : repo.findTop100ByOrderByCreatedAtDesc();
        } else {
            // Merge activities linked by managerId OR departmentId
            Map<Long, ActivityLog> merged = new LinkedHashMap<>();
            if (myEmpId != null) {
                for (ActivityLog a : repo.findTop100ByManagerIdOrderByCreatedAtDesc(myEmpId)) merged.put(a.getId(), a);
            }
            if (myDeptId != null) {
                for (ActivityLog a : repo.findTop100ByDepartmentIdOrderByCreatedAtDesc(myDeptId)) merged.put(a.getId(), a);
            }
            base = new ArrayList<>(merged.values());
            base.sort(Comparator.comparing(ActivityLog::getCreatedAt).reversed());
            if (employeeId != null) {
                base = base.stream().filter(a -> Objects.equals(a.getEmployeeId(), employeeId)).toList();
            }
        }

        if (actionType != null && !actionType.isBlank()) {
            String filter = actionType.trim().toUpperCase();
            base = base.stream().filter(a -> filter.equalsIgnoreCase(a.getActionType())).toList();
        }

        int capped = Math.max(1, Math.min(limit, 100));
        return ResponseEntity.ok(base.stream().limit(capped).toList());
    }
}
