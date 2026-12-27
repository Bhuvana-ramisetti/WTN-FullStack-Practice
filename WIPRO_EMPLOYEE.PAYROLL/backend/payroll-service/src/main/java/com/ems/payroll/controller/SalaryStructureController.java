package com.ems.payroll.controller;

import com.ems.payroll.client.EmployeeClient;
import com.ems.payroll.entity.SalaryStructure;
import com.ems.payroll.repository.SalaryStructureRepository;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/salaries")
@Tag(name = "Salary Structures", description = "Configure Employee Salary Components & Deduction Rules")
public class SalaryStructureController {

    private final SalaryStructureRepository repo;
    private final EmployeeClient employeeClient;

    public SalaryStructureController(SalaryStructureRepository repo, EmployeeClient employeeClient) {
        this.repo = repo;
        this.employeeClient = employeeClient;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<Map<String, Object>>> getAll(Authentication auth) {
        List<SalaryStructure> list = repo.findAll();
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("MANAGER".equals(role) && claims.get("departmentId") != null) {
            Long mgrDept = Long.valueOf(String.valueOf(claims.get("departmentId")));
            list = list.stream().filter(s -> Objects.equals(mgrDept, s.getDepartmentId())).toList();
        }
        return ResponseEntity.ok(list.stream().map(this::toMap).toList());
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<Map<String, Object>> getByEmployee(@PathVariable Long employeeId, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, employeeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own salary structure");
        }
        SalaryStructure ss = repo.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salary structure not configured for this employee"));
        if ("MANAGER".equals(role) && claims.get("departmentId") != null) {
            Long mgrDept = Long.valueOf(String.valueOf(claims.get("departmentId")));
            if (!Objects.equals(mgrDept, ss.getDepartmentId()) && !Objects.equals(myEmpId, employeeId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Managers can only view salary structures in their assigned department");
            }
        }
        return ResponseEntity.ok(toMap(ss));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> saveOrUpdate(@RequestBody SalaryStructure incoming) {
        if (incoming.getEmployeeId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee ID is required");
        }
        SalaryStructure ss = repo.findByEmployeeId(incoming.getEmployeeId()).orElseGet(SalaryStructure::new);
        ss.setEmployeeId(incoming.getEmployeeId());

        // Populate employee metadata via EmployeeService if not supplied
        if (incoming.getEmployeeName() == null || incoming.getEmployeeName().isBlank()) {
            try {
                Map<String, Object> emp = employeeClient.getEmployee(incoming.getEmployeeId());
                if (emp != null) {
                    ss.setEmployeeName(String.valueOf(emp.get("fullName")));
                    ss.setEmployeeCode(String.valueOf(emp.get("employeeCode")));
                    ss.setDesignation(String.valueOf(emp.get("designation")));
                    ss.setDepartmentName(String.valueOf(emp.get("departmentName")));
                    if (emp.get("departmentId") != null) {
                        ss.setDepartmentId(Long.valueOf(String.valueOf(emp.get("departmentId"))));
                    }
                }
            } catch (Exception ignored) {}
        } else {
            ss.setEmployeeName(incoming.getEmployeeName());
            ss.setEmployeeCode(incoming.getEmployeeCode());
            ss.setDesignation(incoming.getDesignation());
            ss.setDepartmentId(incoming.getDepartmentId());
            ss.setDepartmentName(incoming.getDepartmentName());
        }

        ss.setBasicSalary(n(incoming.getBasicSalary()));
        ss.setHra(n(incoming.getHra()));
        ss.setTransportAllowance(n(incoming.getTransportAllowance()));
        ss.setMedicalAllowance(n(incoming.getMedicalAllowance()));
        ss.setSpecialAllowance(n(incoming.getSpecialAllowance()));
        ss.setBonus(n(incoming.getBonus()));
        ss.setIncentive(n(incoming.getIncentive()));
        ss.setProvidentFund(n(incoming.getProvidentFund()));
        ss.setProfessionalTax(n(incoming.getProfessionalTax()));
        ss.setIncomeTax(n(incoming.getIncomeTax()));
        ss.setOtherDeduction(n(incoming.getOtherDeduction()));
        ss.setUnpaidLeaveDeductionRate(incoming.getUnpaidLeaveDeductionRate() != null ? incoming.getUnpaidLeaveDeductionRate() : BigDecimal.ONE);
        ss.setOvertimeRatePerHour(n(incoming.getOvertimeRatePerHour()));
        ss.setEffectiveFrom(incoming.getEffectiveFrom() != null ? incoming.getEffectiveFrom() : LocalDate.now());
        ss.setActive(true);
        return ResponseEntity.ok(toMap(repo.save(ss)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        repo.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Salary structure removed"));
    }

    private BigDecimal n(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    private Map<String, Object> toMap(SalaryStructure s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("employeeId", s.getEmployeeId());
        m.put("employeeCode", s.getEmployeeCode());
        m.put("employeeName", s.getEmployeeName());
        m.put("departmentId", s.getDepartmentId());
        m.put("departmentName", s.getDepartmentName());
        m.put("designation", s.getDesignation());
        m.put("basicSalary", s.getBasicSalary());
        m.put("hra", s.getHra());
        m.put("transportAllowance", s.getTransportAllowance());
        m.put("medicalAllowance", s.getMedicalAllowance());
        m.put("specialAllowance", s.getSpecialAllowance());
        m.put("totalAllowances", s.getTotalAllowances());
        m.put("bonus", s.getBonus());
        m.put("incentive", s.getIncentive());
        m.put("totalBonuses", s.getTotalBonuses());
        m.put("providentFund", s.getProvidentFund());
        m.put("professionalTax", s.getProfessionalTax());
        m.put("incomeTax", s.getIncomeTax());
        m.put("otherDeduction", s.getOtherDeduction());
        m.put("unpaidLeaveDeductionRate", s.getUnpaidLeaveDeductionRate());
        m.put("overtimeRatePerHour", s.getOvertimeRatePerHour());
        m.put("estimatedGross", s.getEstimatedGross());
        m.put("fixedDeductions", s.getFixedDeductions());
        m.put("estimatedNet", s.getEstimatedNet());
        m.put("effectiveFrom", s.getEffectiveFrom());
        m.put("active", s.isActive());
        m.put("updatedAt", s.getUpdatedAt());
        return m;
    }
}
