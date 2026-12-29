package com.ems.payroll.service;

import com.ems.payroll.client.AttendanceClient;
import com.ems.payroll.client.LeaveClient;
import com.ems.payroll.client.NotificationClient;
import com.ems.payroll.entity.PayrollRecord;
import com.ems.payroll.entity.Payslip;
import com.ems.payroll.entity.SalaryStructure;
import com.ems.payroll.repository.PayrollRecordRepository;
import com.ems.payroll.repository.PayslipRepository;
import com.ems.payroll.repository.SalaryStructureRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class PayrollService {

    private static final Logger log = LoggerFactory.getLogger(PayrollService.class);

    private final SalaryStructureRepository salaryRepo;
    private final PayrollRecordRepository payrollRepo;
    private final PayslipRepository payslipRepo;
    private final AttendanceClient attendanceClient;
    private final LeaveClient leaveClient;
    private final NotificationClient notificationClient;

    public PayrollService(SalaryStructureRepository salaryRepo,
                          PayrollRecordRepository payrollRepo,
                          PayslipRepository payslipRepo,
                          AttendanceClient attendanceClient,
                          LeaveClient leaveClient,
                          NotificationClient notificationClient) {
        this.salaryRepo = salaryRepo;
        this.payrollRepo = payrollRepo;
        this.payslipRepo = payslipRepo;
        this.attendanceClient = attendanceClient;
        this.leaveClient = leaveClient;
        this.notificationClient = notificationClient;
    }

    @Transactional
    public PayrollRecord processEmployeePayroll(Long employeeId, int month, int year,
                                                BigDecimal extraBonus, boolean useAttendanceDeduction,
                                                String processedBy) {
        if (payrollRepo.existsByEmployeeIdAndPayrollMonthAndPayrollYear(employeeId, month, year)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payroll already processed for employee ID " + employeeId + " for " + month + "/" + year);
        }

        SalaryStructure ss = salaryRepo.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No salary structure configured for employee ID " + employeeId));

        int totalWorkingDays = countWeekdays(YearMonth.of(year, month));

        double presentDays = totalWorkingDays;
        double halfDays = 0.0;
        double absentDays = 0.0;
        double overtimeHours = 0.0;
        int paidLeaveDays = 0;
        int unpaidLeaveDays = 0;

        // Fetch Attendance summary via Feign
        boolean attendanceFetched = false;
        try {
            Map<String, Object> att = attendanceClient.getMonthlySummary(employeeId, month, year);
            if (att != null && toInt(att.get("recordedDays")) > 0) {
                presentDays = toDouble(att.get("presentDays"));
                halfDays = toDouble(att.get("halfDays"));
                absentDays = toDouble(att.get("absentDays"));
                overtimeHours = toDouble(att.get("totalOvertimeHours"));
                attendanceFetched = true;
            }
        } catch (Exception e) {
            log.warn("AttendanceService unavailable for employee {}: {}", employeeId, e.getMessage());
        }

        // Fetch Approved Leave summary via Feign
        try {
            Map<String, Object> lv = leaveClient.getMonthlySummary(employeeId, month, year);
            if (lv != null) {
                paidLeaveDays = toInt(lv.get("paidLeaveDays"));
                unpaidLeaveDays = toInt(lv.get("unpaidLeaveDays"));
            }
        } catch (Exception e) {
            log.warn("LeaveService unavailable for employee {}: {}", employeeId, e.getMessage());
        }

        if (!attendanceFetched) {
            // Fall back smoothly: assume present except approved leaves
            presentDays = Math.max(0, totalWorkingDays - paidLeaveDays - unpaidLeaveDays);
            absentDays = 0.0;
        }

        PayrollRecord record = calculatePayroll(ss, month, year, totalWorkingDays,
                presentDays, halfDays, paidLeaveDays, unpaidLeaveDays, absentDays,
                overtimeHours,
                extraBonus != null ? extraBonus : BigDecimal.ZERO,
                useAttendanceDeduction, processedBy);

        record = payrollRepo.save(record);
        Payslip payslip = createPayslipForRecord(record);
        notifyEmployeePayroll(record, payslip);
        return record;
    }

    /**
     * Pure calculation method (also directly unit-tested).
     * Gross Salary = Basic + HRA + Allowances + Bonuses
     * Net Salary = Gross Salary - Total Deductions
     */
    public PayrollRecord calculatePayroll(SalaryStructure ss, int month, int year,
                                          int totalWorkingDays, double presentDays, double halfDays,
                                          int paidLeaveDays, int unpaidLeaveDays, double absentDays,
                                          BigDecimal extraBonus, boolean useAttendanceDeduction,
                                          String processedBy) {
        return calculatePayroll(ss, month, year, totalWorkingDays, presentDays, halfDays,
                paidLeaveDays, unpaidLeaveDays, absentDays, 0.0, extraBonus, useAttendanceDeduction, processedBy);
    }

    public PayrollRecord calculatePayroll(SalaryStructure ss, int month, int year,
                                          int totalWorkingDays, double presentDays, double halfDays,
                                          int paidLeaveDays, int unpaidLeaveDays, double absentDays,
                                          double overtimeHours,
                                          BigDecimal extraBonus, boolean useAttendanceDeduction,
                                          String processedBy) {
        double payableDays = Math.min(totalWorkingDays,
                presentDays + (halfDays * 0.5) + paidLeaveDays);
        if (!useAttendanceDeduction) {
            payableDays = Math.max(0, totalWorkingDays - unpaidLeaveDays);
        }

        BigDecimal basic = safe(ss.getBasicSalary());
        BigDecimal hra = safe(ss.getHra());
        BigDecimal transport = safe(ss.getTransportAllowance());
        BigDecimal medical = safe(ss.getMedicalAllowance());
        BigDecimal special = safe(ss.getSpecialAllowance());
        BigDecimal totalAllowances = transport.add(medical).add(special);
        BigDecimal bonuses = safe(ss.getBonus()).add(safe(ss.getIncentive())).add(safe(extraBonus));

        BigDecimal otRate = safe(ss.getOvertimeRatePerHour());
        BigDecimal overtimePay = otRate.multiply(BigDecimal.valueOf(Math.max(0.0, overtimeHours)))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal grossSalary = basic.add(hra).add(totalAllowances).add(bonuses).add(overtimePay)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal dailyRate = totalWorkingDays > 0
                ? basic.add(hra).add(totalAllowances).divide(BigDecimal.valueOf(totalWorkingDays), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal rateMultiplier = ss.getUnpaidLeaveDeductionRate() != null ? ss.getUnpaidLeaveDeductionRate() : BigDecimal.ONE;

        BigDecimal unpaidLeaveDeduction = dailyRate
                .multiply(BigDecimal.valueOf(unpaidLeaveDays))
                .multiply(rateMultiplier)
                .setScale(2, RoundingMode.HALF_UP);

        double effectiveAbsent = useAttendanceDeduction ? absentDays : 0.0;
        BigDecimal halfDayShortfall = useAttendanceDeduction
                ? dailyRate.multiply(BigDecimal.valueOf(halfDays * 0.5)).multiply(rateMultiplier)
                : BigDecimal.ZERO;
        BigDecimal absentDeduction = dailyRate
                .multiply(BigDecimal.valueOf(effectiveAbsent))
                .multiply(rateMultiplier)
                .add(halfDayShortfall)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal pf = safe(ss.getProvidentFund());
        BigDecimal pt = safe(ss.getProfessionalTax());
        BigDecimal tax = safe(ss.getIncomeTax());
        BigDecimal other = safe(ss.getOtherDeduction());

        BigDecimal totalDeductions = pf.add(pt).add(tax).add(other)
                .add(unpaidLeaveDeduction).add(absentDeduction)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal netSalary = grossSalary.subtract(totalDeductions).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        PayrollRecord r = new PayrollRecord();
        r.setEmployeeId(ss.getEmployeeId());
        r.setEmployeeCode(ss.getEmployeeCode());
        r.setEmployeeName(ss.getEmployeeName());
        r.setDepartmentId(ss.getDepartmentId());
        r.setDepartmentName(ss.getDepartmentName());
        r.setDesignation(ss.getDesignation());
        r.setPayrollMonth(month);
        r.setPayrollYear(year);
        r.setTotalWorkingDays(totalWorkingDays);
        r.setPresentDays(presentDays);
        r.setHalfDays(halfDays);
        r.setPaidLeaveDays(paidLeaveDays);
        r.setUnpaidLeaveDays(unpaidLeaveDays);
        r.setAbsentDays(absentDays);
        r.setPayableDays(payableDays);
        r.setBasicSalary(basic);
        r.setHra(hra);
        r.setTransportAllowance(transport);
        r.setMedicalAllowance(medical);
        r.setSpecialAllowance(special);
        r.setTotalAllowances(totalAllowances);
        r.setBonuses(bonuses);
        r.setOvertimeHours(Math.max(0.0, overtimeHours));
        r.setOvertimePay(overtimePay);
        r.setGrossSalary(grossSalary);
        r.setProvidentFund(pf);
        r.setProfessionalTax(pt);
        r.setIncomeTax(tax);
        r.setOtherDeductions(other);
        r.setUnpaidLeaveDeduction(unpaidLeaveDeduction);
        r.setAbsentDeduction(absentDeduction);
        r.setTotalDeductions(totalDeductions);
        r.setNetSalary(netSalary);
        r.setStatus("PROCESSED");
        r.setProcessedBy(processedBy);
        r.setProcessedAt(LocalDateTime.now());
        return r;
    }

    public Payslip createPayslipForRecord(PayrollRecord record) {
        return payslipRepo.findByPayrollRecordId(record.getId()).orElseGet(() -> {
            Payslip ps = new Payslip();
            ps.setPayrollRecordId(record.getId());
            String code = record.getEmployeeCode() != null ? record.getEmployeeCode().replace("-", "") : ("EMP" + record.getEmployeeId());
            ps.setPayslipNumber(String.format("PS-%d%02d-%s", record.getPayrollYear(), record.getPayrollMonth(), code));
            ps.setEmployeeId(record.getEmployeeId());
            ps.setEmployeeCode(record.getEmployeeCode());
            ps.setEmployeeName(record.getEmployeeName());
            ps.setDesignation(record.getDesignation());
            ps.setDepartmentName(record.getDepartmentName());
            ps.setPayrollMonth(record.getPayrollMonth());
            ps.setPayrollYear(record.getPayrollYear());
            ps.setGrossSalary(record.getGrossSalary());
            ps.setTotalDeductions(record.getTotalDeductions());
            ps.setNetSalary(record.getNetSalary());
            ps.setGeneratedAt(LocalDateTime.now());
            ps.setDownloadedCount(0);
            return payslipRepo.save(ps);
        });
    }

    private void notifyEmployeePayroll(PayrollRecord r, Payslip ps) {
        try {
            String period = Month.of(r.getPayrollMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + r.getPayrollYear();
            Map<String, Object> n1 = new HashMap<>();
            n1.put("recipientEmployeeId", r.getEmployeeId());
            n1.put("type", "PAYSLIP_READY");
            n1.put("title", "Payslip Ready for " + period);
            n1.put("message", "Your payroll for " + period + " has been processed. Net Pay: INR " + r.getNetSalary() + ". Payslip #" + ps.getPayslipNumber() + " is ready for PDF download.");
            n1.put("referenceId", ps.getId());
            n1.put("referenceType", "PAYSLIP");
            notificationClient.send(n1);

            Map<String, Object> act = new HashMap<>();
            act.put("employeeId", r.getEmployeeId());
            act.put("employeeName", r.getEmployeeName());
            act.put("departmentId", r.getDepartmentId());
            act.put("actorRole", "ADMIN");
            act.put("actionType", "PAYROLL_PROCESSED");
            act.put("summary", "Payroll processed for " + r.getEmployeeName() + " (" + period + ")");
            act.put("details", "Net Pay: INR " + r.getNetSalary() + " · Payslip #" + ps.getPayslipNumber());
            notificationClient.recordActivity(act);
        } catch (Exception e) {
            log.warn("Notification skipped for payroll {}: {}", r.getId(), e.getMessage());
        }
    }

    private int countWeekdays(YearMonth ym) {
        int c = 0;
        for (int i = 1; i <= ym.lengthOfMonth(); i++) {
            DayOfWeek d = ym.atDay(i).getDayOfWeek();
            if (d != DayOfWeek.SATURDAY && d != DayOfWeek.SUNDAY) c++;
        }
        return c;
    }

    private BigDecimal safe(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    private int toInt(Object v) { return v == null ? 0 : (int) Math.round(Double.parseDouble(String.valueOf(v))); }
    private double toDouble(Object v) { return v == null ? 0.0 : Double.parseDouble(String.valueOf(v)); }
}
