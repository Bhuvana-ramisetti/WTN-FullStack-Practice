package com.ems.employee.controller;

import com.ems.employee.client.AuthClient;
import com.ems.employee.client.DepartmentClient;
import com.ems.employee.entity.Employee;
import com.ems.employee.repository.EmployeeRepository;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/employees")
@Tag(name = "Employees", description = "Employee Profile & Directory Management APIs")
public class EmployeeController {

    private final EmployeeRepository employeeRepository;
    private final DepartmentClient departmentClient;
    private final AuthClient authClient;

    private static final String[] COLORS = {"#0f2544", "#1b3a63", "#2b5c8f", "#1e6f73", "#4c5c96", "#3d4f6f"};

    public EmployeeController(EmployeeRepository employeeRepository,
                              DepartmentClient departmentClient,
                              AuthClient authClient) {
        this.employeeRepository = employeeRepository;
        this.departmentClient = departmentClient;
        this.authClient = authClient;
    }

    public static class EmployeeRequest {
        @NotBlank(message = "First name is required")
        public String firstName;
        public String lastName;
        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        public String email;
        public String phone;
        public String address;
        public LocalDate dateOfBirth;
        public String gender;
        public String designation;
        public LocalDate joiningDate;
        public String employmentType;
        public String status;
        public Long departmentId;
        public String departmentName;
        public Long managerId;
        public String emergencyContact;
        public String bankAccountNumber;
        public String bankName;
        // Optional login account creation when Admin adds employee
        public Boolean createLoginAccount;
        public String password;
        public String role;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<Map<String, Object>>> getAll(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String status,
            Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("MANAGER".equals(role)) {
            Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
            Long myDeptId = resolveLiveDepartmentId(myEmpId, claims);
            List<Employee> list = employeeRepository.search(q, null, status).stream()
                    .filter(e -> (myEmpId != null && Objects.equals(e.getManagerId(), myEmpId))
                            || (myDeptId != null && Objects.equals(e.getDepartmentId(), myDeptId)))
                    .toList();
            return ResponseEntity.ok(list.stream().map(this::toMap).toList());
        }
        List<Employee> list = employeeRepository.search(q, departmentId, status);
        return ResponseEntity.ok(list.stream().map(this::toMap).toList());
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getMe(Authentication auth) {
        Employee emp = employeeRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee profile not found"));
        return ResponseEntity.ok(toMap(emp));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id, Authentication auth) {
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role"));
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, emp.getId()) && !emp.getEmail().equalsIgnoreCase(auth.getName())) {
            throw new AccessDeniedException("Employees can only view their own profile");
        }
        if ("MANAGER".equals(role) && !Objects.equals(myEmpId, emp.getId())) {
            Long mgrDept = resolveLiveDepartmentId(myEmpId, claims);
            boolean isDirectReport = myEmpId != null && Objects.equals(myEmpId, emp.getManagerId());
            boolean isSameDept = mgrDept != null && Objects.equals(mgrDept, emp.getDepartmentId());
            if (!isDirectReport && !isSameDept) {
                throw new AccessDeniedException("Managers can only view employees assigned to them or their department");
            }
        }
        return ResponseEntity.ok(toMap(emp));
    }

    @GetMapping("/department/{departmentId}")
    public ResponseEntity<List<Map<String, Object>>> getByDepartment(@PathVariable Long departmentId) {
        return ResponseEntity.ok(employeeRepository.findByDepartmentId(departmentId).stream().map(this::toMap).toList());
    }

    @GetMapping("/managers")
    public ResponseEntity<List<Map<String, Object>>> getManagers() {
        List<Employee> list = employeeRepository.findAll().stream()
                .filter(e -> "ACTIVE".equalsIgnoreCase(e.getStatus()) && "MANAGER".equalsIgnoreCase(e.getRole()))
                .toList();
        return ResponseEntity.ok(list.stream().map(this::toMap).toList());
    }

    @GetMapping("/assigned")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<Map<String, Object>>> getAssignedEmployees(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("ADMIN".equals(role)) {
            return ResponseEntity.ok(employeeRepository.findAll().stream().map(this::toMap).toList());
        }
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        Long myDeptId = resolveLiveDepartmentId(myEmpId, claims);
        List<Employee> list = employeeRepository.findAll().stream()
                .filter(e -> (myEmpId != null && Objects.equals(e.getManagerId(), myEmpId))
                        || (myDeptId != null && Objects.equals(e.getDepartmentId(), myDeptId) && !Objects.equals(e.getId(), myEmpId)))
                .toList();
        return ResponseEntity.ok(list.stream().map(this::toMap).toList());
    }

    @PutMapping("/internal/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> syncRole(@PathVariable Long id, @RequestParam String role) {
        employeeRepository.findById(id).ifPresent(e -> {
            e.setRole(role.trim().toUpperCase());
            employeeRepository.save(e);
        });
        return ResponseEntity.ok().build();
    }

    @PutMapping("/internal/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> syncStatusInternal(@PathVariable Long id, @RequestParam String status) {
        String normalized = status.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be ACTIVE or INACTIVE");
        }
        employeeRepository.findById(id).ifPresent(e -> {
            e.setStatus(normalized);
            employeeRepository.save(e);
        });
        return ResponseEntity.ok().build();
    }

    @PutMapping("/internal/{id}/department")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> syncDepartmentInternal(@PathVariable Long id, @RequestParam Long departmentId) {
        employeeRepository.findById(id).ifPresent(e -> {
            e.setDepartmentId(departmentId);
            e.setDepartmentName(resolveDeptName(departmentId, e.getDepartmentName()));
            employeeRepository.save(e);
        });
        return ResponseEntity.ok().build();
    }

    @GetMapping("/active")
    public ResponseEntity<List<Map<String, Object>>> getActive() {
        return ResponseEntity.ok(employeeRepository.findByStatus("ACTIVE").stream().map(this::toMap).toList());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody EmployeeRequest req) {
        if (employeeRepository.existsByEmailIgnoreCase(req.email.trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An employee with this email already exists");
        }
        Employee e = new Employee();
        e.setEmployeeCode(generateNextCode());
        applyFields(e, req);
        e.setEmail(req.email.trim().toLowerCase());
        e.setStatus(req.status != null && !req.status.isBlank() ? req.status.toUpperCase() : "ACTIVE");
        e.setAvatarColor(COLORS[Math.abs(e.getEmail().hashCode()) % COLORS.length]);
        if (req.role != null && !req.role.isBlank()) e.setRole(req.role.toUpperCase());
        e = employeeRepository.save(e);

        if (Boolean.TRUE.equals(req.createLoginAccount) && req.password != null && !req.password.isBlank()) {
            try {
                Map<String, Object> authReq = new HashMap<>();
                authReq.put("fullName", e.getFullName());
                authReq.put("email", e.getEmail());
                authReq.put("password", req.password);
                authReq.put("role", req.role != null ? req.role.toUpperCase() : "EMPLOYEE");
                authReq.put("employeeId", e.getId());
                authReq.put("departmentId", e.getDepartmentId());
                Map<String, Object> created = authClient.createUser(authReq);
                if (created != null && created.get("user") instanceof Map<?, ?> u && u.get("id") != null) {
                    e.setUserId(Long.valueOf(String.valueOf(u.get("id"))));
                    e = employeeRepository.save(e);
                }
            } catch (Exception ex) {
                employeeRepository.delete(e);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Could not create login account in AuthService: " + ex.getMessage());
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(e));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> update(@PathVariable Long id, @RequestBody EmployeeRequest req, Authentication auth) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role"));
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;

        if ("EMPLOYEE".equals(role)) {
            if (!Objects.equals(myEmpId, e.getId()) && !e.getEmail().equalsIgnoreCase(auth.getName())) {
                throw new AccessDeniedException("Employees can only edit their own contact details");
            }
            if (req.phone != null) e.setPhone(req.phone);
            if (req.address != null) e.setAddress(req.address);
            if (req.emergencyContact != null) e.setEmergencyContact(req.emergencyContact);
            return ResponseEntity.ok(toMap(employeeRepository.save(e)));
        }

        if ("MANAGER".equals(role) && !Objects.equals(myEmpId, e.getId())) {
            throw new AccessDeniedException("Only Admins can update other employees' full profiles");
        }

        Long oldDept = e.getDepartmentId();
        String oldStatus = e.getStatus();
        String oldName = e.getFullName();
        applyFields(e, req);
        if (req.status != null && !req.status.isBlank()) e.setStatus(req.status.toUpperCase());
        e = employeeRepository.save(e);

        if (!Objects.equals(oldName, e.getFullName())) {
            String newName = e.getFullName();
            for (Employee report : employeeRepository.findByManagerId(e.getId())) {
                report.setManagerName(newName);
                employeeRepository.save(report);
            }
        }
        if (e.getDepartmentId() != null && !Objects.equals(oldDept, e.getDepartmentId())) {
            try { authClient.syncDepartment(e.getId(), e.getDepartmentId()); } catch (Exception ignored) {}
        }
        if (!Objects.equals(oldStatus, e.getStatus())) {
            try { authClient.syncStatus(e.getId(), "ACTIVE".equalsIgnoreCase(e.getStatus())); } catch (Exception ignored) {}
        }
        return ResponseEntity.ok(toMap(e));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateStatus(@PathVariable Long id, @RequestParam String status) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        String normalized = status.toUpperCase();
        if (!normalized.equals("ACTIVE") && !normalized.equals("INACTIVE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be ACTIVE or INACTIVE");
        }
        e.setStatus(normalized);
        e = employeeRepository.save(e);
        try { authClient.syncStatus(e.getId(), "ACTIVE".equals(normalized)); } catch (Exception ignored) {}
        return ResponseEntity.ok(toMap(e));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        e.setStatus("INACTIVE");
        employeeRepository.save(e);
        try { authClient.syncStatus(e.getId(), false); } catch (Exception ignored) {}
        return ResponseEntity.ok(Map.of("message", "Employee deactivated successfully"));
    }

    @PostMapping("/internal/sync")
    public ResponseEntity<Map<String, Object>> syncFromAuth(@RequestBody Map<String, Object> body) {
        String email = String.valueOf(body.get("email")).trim().toLowerCase();
        Optional<Employee> existing = employeeRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            Employee ex = existing.get();
            boolean changed = false;
            if (ex.getUserId() == null && body.get("userId") != null) {
                ex.setUserId(Long.valueOf(String.valueOf(body.get("userId"))));
                changed = true;
            }
            if ((ex.getRole() == null || ex.getRole().isBlank()) && body.get("role") != null && !String.valueOf(body.get("role")).isBlank()) {
                ex.setRole(String.valueOf(body.get("role")).trim().toUpperCase());
                changed = true;
            }
            if ((ex.getPhone() == null || ex.getPhone().isBlank()) && body.get("phone") != null && !String.valueOf(body.get("phone")).isBlank()) {
                ex.setPhone(String.valueOf(body.get("phone")).trim());
                changed = true;
            }
            if ((ex.getDesignation() == null || ex.getDesignation().isBlank()) && body.get("designation") != null && !String.valueOf(body.get("designation")).isBlank()) {
                ex.setDesignation(String.valueOf(body.get("designation")).trim());
                changed = true;
            }
            return ResponseEntity.ok(toMap(changed ? employeeRepository.save(ex) : ex));
        }
        Employee e = new Employee();
        e.setEmployeeCode(generateNextCode());
        e.setFirstName(String.valueOf(body.getOrDefault("firstName", "Employee")));
        e.setLastName(String.valueOf(body.getOrDefault("lastName", "")));
        e.setEmail(email);
        e.setPhone(body.get("phone") != null ? String.valueOf(body.get("phone")) : "");
        e.setDesignation(body.get("designation") != null ? String.valueOf(body.get("designation")) : "Associate");
        e.setJoiningDate(LocalDate.now());
        e.setStatus("ACTIVE");
        e.setAvatarColor(COLORS[Math.abs(email.hashCode()) % COLORS.length]);
        if (body.get("userId") != null) e.setUserId(Long.valueOf(String.valueOf(body.get("userId"))));
        if (body.get("role") != null && !String.valueOf(body.get("role")).isBlank()) {
            e.setRole(String.valueOf(body.get("role")).trim().toUpperCase());
        }
        if (body.get("departmentId") != null) {
            Long deptId = Long.valueOf(String.valueOf(body.get("departmentId")));
            e.setDepartmentId(deptId);
            e.setDepartmentName(resolveDeptName(deptId, null));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(toMap(employeeRepository.save(e)));
    }

    @GetMapping("/stats/dashboard")
    public ResponseEntity<Map<String, Object>> dashboardStats() {
        List<Employee> all = employeeRepository.findAll();
        long active = all.stream().filter(e -> "ACTIVE".equals(e.getStatus())).count();
        long inactive = all.size() - active;
        long totalManagers = all.stream().filter(e -> "MANAGER".equalsIgnoreCase(e.getRole())).count();
        Map<String, Long> byDept = new LinkedHashMap<>();
        for (Employee e : all) {
            String key = e.getDepartmentName() != null ? e.getDepartmentName() : "Unassigned";
            byDept.merge(key, 1L, Long::sum);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalEmployees", all.size());
        res.put("totalManagers", totalManagers);
        res.put("activeEmployees", active);
        res.put("inactiveEmployees", inactive);
        res.put("byDepartment", byDept);
        res.put("recentEmployees", employeeRepository.findTop5ByOrderByCreatedAtDesc().stream().map(this::toMap).toList());
        return ResponseEntity.ok(res);
    }

    private void applyFields(Employee e, EmployeeRequest req) {
        if (req.firstName != null && !req.firstName.isBlank()) e.setFirstName(req.firstName.trim());
        if (req.lastName != null) e.setLastName(req.lastName.trim());
        if (req.phone != null) e.setPhone(req.phone.trim());
        if (req.address != null) e.setAddress(req.address.trim());
        if (req.dateOfBirth != null) e.setDateOfBirth(req.dateOfBirth);
        if (req.gender != null) e.setGender(req.gender);
        if (req.designation != null) e.setDesignation(req.designation.trim());
        if (req.joiningDate != null) e.setJoiningDate(req.joiningDate);
        if (req.employmentType != null && !req.employmentType.isBlank()) e.setEmploymentType(req.employmentType.toUpperCase());
        if (req.departmentId != null) {
            e.setDepartmentId(req.departmentId);
            e.setDepartmentName(resolveDeptName(req.departmentId, req.departmentName));
        } else if (req.departmentName != null) {
            e.setDepartmentName(req.departmentName);
        }
        if (req.managerId != null) {
            if (e.getId() != null && Objects.equals(req.managerId, e.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An employee cannot be assigned as their own manager");
            }
            Employee mgr = employeeRepository.findById(req.managerId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assigned manager not found"));
            if (!"ACTIVE".equalsIgnoreCase(mgr.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only ACTIVE managers can be assigned to employees");
            }
            if (!"MANAGER".equalsIgnoreCase(mgr.getRole())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected employee does not have the MANAGER role");
            }
            e.setManagerId(mgr.getId());
            e.setManagerName(mgr.getFullName());
        } else {
            e.setManagerId(null);
            e.setManagerName(null);
        }
        if (req.role != null && !req.role.isBlank()) {
            e.setRole(req.role.trim().toUpperCase());
        }
        if (req.emergencyContact != null) e.setEmergencyContact(req.emergencyContact);
        if (req.bankAccountNumber != null) e.setBankAccountNumber(req.bankAccountNumber);
        if (req.bankName != null) e.setBankName(req.bankName);
    }

    private Long resolveLiveDepartmentId(Long empId, Claims claims) {
        if (empId != null) {
            Optional<Employee> opt = employeeRepository.findById(empId);
            if (opt.isPresent() && opt.get().getDepartmentId() != null) {
                return opt.get().getDepartmentId();
            }
        }
        return claims.get("departmentId") != null ? Long.valueOf(String.valueOf(claims.get("departmentId"))) : null;
    }

    private String resolveDeptName(Long deptId, String fallback) {
        if (deptId == null) return fallback;
        try {
            Map<String, Object> d = departmentClient.getDepartment(deptId);
            if (d != null && d.get("name") != null) return String.valueOf(d.get("name"));
        } catch (Exception ignored) {}
        return fallback;
    }

    private String generateNextCode() {
        long next = 1001 + employeeRepository.count();
        while (employeeRepository.findByEmployeeCode("WIP-" + next).isPresent()) {
            next++;
        }
        return "WIP-" + next;
    }

    private Map<String, Object> toMap(Employee e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("employeeCode", e.getEmployeeCode());
        m.put("firstName", e.getFirstName());
        m.put("lastName", e.getLastName());
        m.put("fullName", e.getFullName());
        m.put("email", e.getEmail());
        m.put("phone", e.getPhone());
        m.put("address", e.getAddress());
        m.put("dateOfBirth", e.getDateOfBirth());
        m.put("gender", e.getGender());
        m.put("designation", e.getDesignation());
        m.put("joiningDate", e.getJoiningDate());
        m.put("employmentType", e.getEmploymentType());
        m.put("status", e.getStatus());
        m.put("departmentId", e.getDepartmentId());
        m.put("departmentName", e.getDepartmentName());
        m.put("managerId", e.getManagerId());
        m.put("managerName", e.getManagerName());
        m.put("role", e.getRole() != null ? e.getRole() : "EMPLOYEE");
        m.put("userId", e.getUserId());
        m.put("emergencyContact", e.getEmergencyContact());
        m.put("bankAccountNumber", e.getBankAccountNumber());
        m.put("bankName", e.getBankName());
        m.put("avatarColor", e.getAvatarColor());
        m.put("createdAt", e.getCreatedAt());
        return m;
    }
}
