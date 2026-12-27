package com.ems.payroll.controller;

import com.ems.payroll.entity.PayrollRecord;
import com.ems.payroll.entity.Payslip;
import com.ems.payroll.entity.SalaryStructure;
import com.ems.payroll.repository.PayrollRecordRepository;
import com.ems.payroll.repository.PayslipRepository;
import com.ems.payroll.repository.SalaryStructureRepository;
import com.ems.payroll.service.PayrollService;
import com.ems.payroll.service.PayslipPdfService;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/payroll")
@Tag(name = "Payroll & Payslips", description = "Monthly Payroll Processing & PDF Payslip Generation")
public class PayrollController {

    private final PayrollService payrollService;
    private final PayslipPdfService pdfService;
    private final PayrollRecordRepository payrollRepo;
    private final PayslipRepository payslipRepo;
    private final SalaryStructureRepository salaryRepo;

    public PayrollController(PayrollService payrollService,
                             PayslipPdfService pdfService,
                             PayrollRecordRepository payrollRepo,
                             PayslipRepository payslipRepo,
                             SalaryStructureRepository salaryRepo) {
        this.payrollService = payrollService;
        this.pdfService = pdfService;
        this.payrollRepo = payrollRepo;
        this.payslipRepo = payslipRepo;
        this.salaryRepo = salaryRepo;
    }

    @PostMapping("/process")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PayrollRecord> processSingle(@RequestBody Map<String, Object> body, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = Long.valueOf(String.valueOf(body.get("employeeId")));
        int month = Integer.parseInt(String.valueOf(body.get("month")));
        int year = Integer.parseInt(String.valueOf(body.get("year")));
        BigDecimal extraBonus = body.get("extraBonus") != null && !String.valueOf(body.get("extraBonus")).isBlank()
                ? new BigDecimal(String.valueOf(body.get("extraBonus"))) : BigDecimal.ZERO;
        boolean useAtt = body.get("useAttendanceDeduction") == null || Boolean.parseBoolean(String.valueOf(body.get("useAttendanceDeduction")));
        String by = String.valueOf(claims.get("fullName"));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(payrollService.processEmployeePayroll(empId, month, year, extraBonus, useAtt, by));
    }

    @PostMapping("/process-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> processAll(@RequestBody Map<String, Object> body, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        int month = Integer.parseInt(String.valueOf(body.get("month")));
        int year = Integer.parseInt(String.valueOf(body.get("year")));
        boolean useAtt = body.get("useAttendanceDeduction") == null || Boolean.parseBoolean(String.valueOf(body.get("useAttendanceDeduction")));
        String by = String.valueOf(claims.get("fullName"));

        List<SalaryStructure> structures = salaryRepo.findByActiveTrue();
        List<PayrollRecord> processed = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (SalaryStructure ss : structures) {
            try {
                processed.add(payrollService.processEmployeePayroll(ss.getEmployeeId(), month, year, BigDecimal.ZERO, useAtt, by));
            } catch (ResponseStatusException e) {
                skipped.add(ss.getEmployeeName() + ": " + e.getReason());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("month", month);
        result.put("year", year);
        result.put("processedCount", processed.size());
        result.put("skippedCount", skipped.size());
        result.put("skippedDetails", skipped);
        result.put("records", processed);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/records")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<PayrollRecord>> getRecords(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication auth) {
        List<PayrollRecord> list = (month != null && year != null)
                ? payrollRepo.findByPayrollMonthAndPayrollYearOrderByEmployeeNameAsc(month, year)
                : payrollRepo.findAllByOrderByPayrollYearDescPayrollMonthDescProcessedAtDesc();
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("MANAGER".equals(role) && claims.get("departmentId") != null) {
            Long mgrDept = Long.valueOf(String.valueOf(claims.get("departmentId")));
            list = list.stream().filter(r -> Objects.equals(mgrDept, r.getDepartmentId())).toList();
        }
        return ResponseEntity.ok(list);
    }

    @GetMapping("/records/{id}")
    public ResponseEntity<PayrollRecord> getRecordById(@PathVariable Long id, Authentication auth) {
        PayrollRecord r = payrollRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll record not found"));
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, r.getEmployeeId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own payroll record");
        }
        if ("MANAGER".equals(role) && claims.get("departmentId") != null) {
            Long mgrDept = Long.valueOf(String.valueOf(claims.get("departmentId")));
            if (!Objects.equals(mgrDept, r.getDepartmentId()) && !Objects.equals(myEmpId, r.getEmployeeId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Managers can only view payroll for their assigned department");
            }
        }
        return ResponseEntity.ok(r);
    }

    @PutMapping("/records/{id}/mark-paid")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PayrollRecord> markPaid(@PathVariable Long id) {
        PayrollRecord r = payrollRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payroll record not found"));
        r.setStatus("PAID");
        r.setPaidAt(LocalDateTime.now());
        return ResponseEntity.ok(payrollRepo.save(r));
    }

    @GetMapping("/payslips/my")
    public ResponseEntity<List<Payslip>> getMyPayslips(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : 0L;
        return ResponseEntity.ok(payslipRepo.findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(myEmpId));
    }

    @GetMapping("/payslips")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Payslip>> getAllPayslips(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long employeeId) {
        if (employeeId != null) {
            return ResponseEntity.ok(payslipRepo.findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(employeeId));
        }
        if (month != null && year != null) {
            return ResponseEntity.ok(payslipRepo.findByPayrollMonthAndPayrollYearOrderByEmployeeNameAsc(month, year));
        }
        return ResponseEntity.ok(payslipRepo.findAllByOrderByPayrollYearDescPayrollMonthDescGeneratedAtDesc());
    }

    @GetMapping("/payslips/{id}")
    public ResponseEntity<Map<String, Object>> getPayslipDetails(@PathVariable Long id, Authentication auth) {
        Payslip ps = payslipRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found"));
        enforceOwnership(ps, auth);
        PayrollRecord rec = payrollRepo.findById(ps.getPayrollRecordId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Linked payroll record not found"));
        return ResponseEntity.ok(Map.of("payslip", ps, "payrollRecord", rec));
    }

    @GetMapping(value = "/payslips/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> downloadPayslipPdf(@PathVariable Long id, Authentication auth) {
        Payslip ps = payslipRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found"));
        enforceOwnership(ps, auth);
        PayrollRecord rec = payrollRepo.findById(ps.getPayrollRecordId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Linked payroll record not found"));

        byte[] pdf = pdfService.generatePayslipPdf(ps, rec);
        ps.setDownloadedCount((ps.getDownloadedCount() == null ? 0 : ps.getDownloadedCount()) + 1);
        payslipRepo.save(ps);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + ps.getPayslipNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/stats/dashboard")
    public ResponseEntity<Map<String, Object>> dashboardStats() {
        List<PayrollRecord> all = payrollRepo.findAll();
        // Find latest month in DB or fallback to previous month
        int year = LocalDate.now().minusMonths(1).getYear();
        int month = LocalDate.now().minusMonths(1).getMonthValue();
        List<PayrollRecord> latest = payrollRepo.findByPayrollMonthAndPayrollYearOrderByEmployeeNameAsc(month, year);
        if (latest.isEmpty() && !all.isEmpty()) {
            year = all.get(0).getPayrollYear();
            month = all.get(0).getPayrollMonth();
            latest = payrollRepo.findByPayrollMonthAndPayrollYearOrderByEmployeeNameAsc(month, year);
        }

        BigDecimal totalGross = latest.stream().map(PayrollRecord::getGrossSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDeductions = latest.stream().map(PayrollRecord::getTotalDeductions).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalNet = latest.stream().map(PayrollRecord::getNetSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidCount = latest.stream().filter(r -> "PAID".equals(r.getStatus())).count();

        Map<String, Object> trendMap = new LinkedHashMap<>();
        all.stream()
           .sorted(Comparator.comparingInt(PayrollRecord::getPayrollYear).thenComparingInt(PayrollRecord::getPayrollMonth))
           .forEach(r -> {
               String k = String.format("%d-%02d", r.getPayrollYear(), r.getPayrollMonth());
               BigDecimal prev = (BigDecimal) trendMap.getOrDefault(k, BigDecimal.ZERO);
               trendMap.put(k, prev.add(r.getNetSalary()));
           });

        List<Map<String, Object>> trend = new ArrayList<>();
        trendMap.forEach((k, v) -> trend.add(Map.of("period", k, "totalNetPayroll", v)));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("month", month);
        res.put("year", year);
        res.put("processedEmployees", latest.size());
        res.put("paidCount", paidCount);
        res.put("totalGross", totalGross);
        res.put("totalDeductions", totalDeductions);
        res.put("totalNet", totalNet);
        res.put("monthlyTrend", trend);
        return ResponseEntity.ok(res);
    }

    private void enforceOwnership(Payslip ps, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, ps.getEmployeeId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access your own payslips");
        }
        if ("MANAGER".equals(role) && !Objects.equals(myEmpId, ps.getEmployeeId())) {
            PayrollRecord rec = payrollRepo.findById(ps.getPayrollRecordId()).orElse(null);
            Long mgrDept = claims.get("departmentId") != null ? Long.valueOf(String.valueOf(claims.get("departmentId"))) : null;
            if (rec == null || mgrDept == null || !Objects.equals(mgrDept, rec.getDepartmentId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Managers can only access their own or authorized department payslips");
            }
        }
    }
}
