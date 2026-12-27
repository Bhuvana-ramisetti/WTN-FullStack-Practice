package com.ems.department.controller;

import com.ems.department.client.EmployeeClient;
import com.ems.department.entity.Department;
import com.ems.department.repository.DepartmentRepository;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/departments")
@Tag(name = "Departments", description = "Department Management APIs")
public class DepartmentController {

    private final DepartmentRepository departmentRepository;
    private final EmployeeClient employeeClient;

    public DepartmentController(DepartmentRepository departmentRepository, EmployeeClient employeeClient) {
        this.departmentRepository = departmentRepository;
        this.employeeClient = employeeClient;
    }

    public static class DepartmentRequest {
        @NotBlank(message = "Department code is required")
        public String code;
        @NotBlank(message = "Department name is required")
        public String name;
        public String description;
        public Long managerId;
        public String managerName;
        public String location;
        public BigDecimal budget;
        public Boolean active;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAll() {
        List<Department> depts = departmentRepository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Department d : depts) {
            Map<String, Object> m = toMap(d);
            try {
                List<Map<String, Object>> emps = employeeClient.getEmployeesByDepartment(d.getId());
                m.put("employeeCount", emps != null ? emps.size() : 0);
            } catch (Exception e) {
                m.put("employeeCount", 0);
            }
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        Map<String, Object> m = toMap(d);
        try {
            List<Map<String, Object>> emps = employeeClient.getEmployeesByDepartment(d.getId());
            m.put("employees", emps != null ? emps : List.of());
            m.put("employeeCount", emps != null ? emps.size() : 0);
        } catch (Exception e) {
            m.put("employees", List.of());
            m.put("employeeCount", 0);
        }
        return ResponseEntity.ok(m);
    }

    @GetMapping("/{id}/employees")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<Map<String, Object>>> getDepartmentEmployees(@PathVariable Long id, Authentication auth) {
        if (!departmentRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found");
        }
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("MANAGER".equals(role)) {
            Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
            Long mgrDept = resolveLiveManagerDept(myEmpId, claims);
            if (mgrDept != null && !Objects.equals(mgrDept, id)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Managers can only view employees in their assigned department");
            }
        }
        try {
            return ResponseEntity.ok(employeeClient.getEmployeesByDepartment(id));
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Department> create(@Valid @RequestBody DepartmentRequest req) {
        if (departmentRepository.existsByCodeIgnoreCase(req.code.trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department code already exists");
        }
        if (departmentRepository.existsByNameIgnoreCase(req.name.trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department name already exists");
        }
        Department d = new Department();
        d.setCode(req.code.trim().toUpperCase());
        d.setName(req.name.trim());
        d.setDescription(req.description);
        d.setLocation(req.location);
        d.setBudget(req.budget);
        d.setManagerId(req.managerId);
        d.setManagerName(req.managerId != null ? resolveActiveManagerName(req.managerId, req.managerName) : null);
        d.setActive(req.active == null || req.active);
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentRepository.save(d));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Department> update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest req) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        d.setCode(req.code.trim().toUpperCase());
        d.setName(req.name.trim());
        d.setDescription(req.description);
        d.setLocation(req.location);
        d.setBudget(req.budget);
        d.setManagerId(req.managerId);
        d.setManagerName(req.managerId != null ? resolveActiveManagerName(req.managerId, req.managerName) : null);
        if (req.active != null) d.setActive(req.active);
        return ResponseEntity.ok(departmentRepository.save(d));
    }

    @PutMapping("/{id}/assign-manager")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Department> assignManager(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        Long managerId = body.get("managerId") != null ? Long.valueOf(String.valueOf(body.get("managerId"))) : null;
        String managerName = body.get("managerName") != null ? String.valueOf(body.get("managerName")) : null;
        d.setManagerId(managerId);
        d.setManagerName(managerId != null ? resolveActiveManagerName(managerId, managerName) : null);
        return ResponseEntity.ok(departmentRepository.save(d));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        try {
            List<Map<String, Object>> emps = employeeClient.getEmployeesByDepartment(id);
            if (emps != null && !emps.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Cannot delete department with " + emps.size() + " assigned employee(s). Reassign them first.");
            }
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (Exception ignored) {}
        departmentRepository.delete(d);
        return ResponseEntity.ok(Map.of("message", "Department deleted successfully"));
    }

    @GetMapping("/stats/count")
    public ResponseEntity<Map<String, Object>> count() {
        return ResponseEntity.ok(Map.of(
                "total", departmentRepository.count(),
                "active", departmentRepository.findByActiveTrue().size()
        ));
    }

    private Long resolveLiveManagerDept(Long empId, Claims claims) {
        if (empId != null) {
            try {
                Map<String, Object> emp = employeeClient.getEmployeeById(empId);
                if (emp != null && emp.get("departmentId") != null) {
                    return Long.valueOf(String.valueOf(emp.get("departmentId")));
                }
            } catch (Exception ignored) {}
        }
        return claims.get("departmentId") != null ? Long.valueOf(String.valueOf(claims.get("departmentId"))) : null;
    }

    private String resolveActiveManagerName(Long managerId, String fallback) {
        if (managerId == null) return fallback;
        try {
            Map<String, Object> emp = employeeClient.getEmployeeById(managerId);
            if (emp == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected manager does not exist");
            }
            if (!"ACTIVE".equalsIgnoreCase(String.valueOf(emp.get("status")))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only ACTIVE managers can be assigned to a department");
            }
            if (!"MANAGER".equalsIgnoreCase(String.valueOf(emp.get("role")))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected employee does not have the MANAGER role");
            }
            if (emp.get("fullName") != null) return String.valueOf(emp.get("fullName"));
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (Exception ignored) {}
        return fallback;
    }

    private Map<String, Object> toMap(Department d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("code", d.getCode());
        m.put("name", d.getName());
        m.put("description", d.getDescription());
        m.put("managerId", d.getManagerId());
        m.put("managerName", d.getManagerName());
        m.put("location", d.getLocation());
        m.put("budget", d.getBudget());
        m.put("active", d.isActive());
        m.put("createdAt", d.getCreatedAt());
        m.put("updatedAt", d.getUpdatedAt());
        return m;
    }
}
