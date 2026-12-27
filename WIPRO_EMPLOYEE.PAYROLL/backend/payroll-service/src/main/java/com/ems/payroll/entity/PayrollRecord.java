package com.ems.payroll.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payroll_records", uniqueConstraints = {
        @UniqueConstraint(name = "uk_payroll_emp_month_year", columnNames = {"employee_id", "payroll_month", "payroll_year"})
}, indexes = {
        @Index(name = "idx_payroll_period", columnList = "payroll_year,payroll_month"),
        @Index(name = "idx_payroll_emp", columnList = "employee_id")
})
public class PayrollRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long employeeId;

    @Column(length = 30)
    private String employeeCode;

    @Column(length = 150)
    private String employeeName;

    private Long departmentId;

    @Column(length = 100)
    private String departmentName;

    @Column(length = 120)
    private String designation;

    @Column(nullable = false)
    private Integer payrollMonth;

    @Column(nullable = false)
    private Integer payrollYear;

    private Integer totalWorkingDays = 0;
    private Double presentDays = 0.0;
    private Double halfDays = 0.0;
    private Integer paidLeaveDays = 0;
    private Integer unpaidLeaveDays = 0;
    private Double absentDays = 0.0;
    private Double payableDays = 0.0;

    @Column(precision = 12, scale = 2) private BigDecimal basicSalary = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal hra = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal transportAllowance = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal medicalAllowance = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal specialAllowance = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal totalAllowances = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal bonuses = BigDecimal.ZERO;
    private Double overtimeHours = 0.0;
    @Column(precision = 12, scale = 2) private BigDecimal overtimePay = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal grossSalary = BigDecimal.ZERO;

    @Column(precision = 12, scale = 2) private BigDecimal providentFund = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal professionalTax = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal incomeTax = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal otherDeductions = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal unpaidLeaveDeduction = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal absentDeduction = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2) private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(precision = 12, scale = 2) private BigDecimal netSalary = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String status = "PROCESSED"; // PROCESSED, PAID

    @Column(length = 120)
    private String processedBy;

    private LocalDateTime processedAt;
    private LocalDateTime paidAt;

    @PrePersist
    protected void onCreate() {
        if (processedAt == null) processedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public Integer getPayrollMonth() { return payrollMonth; }
    public void setPayrollMonth(Integer payrollMonth) { this.payrollMonth = payrollMonth; }
    public Integer getPayrollYear() { return payrollYear; }
    public void setPayrollYear(Integer payrollYear) { this.payrollYear = payrollYear; }
    public Integer getTotalWorkingDays() { return totalWorkingDays; }
    public void setTotalWorkingDays(Integer totalWorkingDays) { this.totalWorkingDays = totalWorkingDays; }
    public Double getPresentDays() { return presentDays; }
    public void setPresentDays(Double presentDays) { this.presentDays = presentDays; }
    public Double getHalfDays() { return halfDays; }
    public void setHalfDays(Double halfDays) { this.halfDays = halfDays; }
    public Integer getPaidLeaveDays() { return paidLeaveDays; }
    public void setPaidLeaveDays(Integer paidLeaveDays) { this.paidLeaveDays = paidLeaveDays; }
    public Integer getUnpaidLeaveDays() { return unpaidLeaveDays; }
    public void setUnpaidLeaveDays(Integer unpaidLeaveDays) { this.unpaidLeaveDays = unpaidLeaveDays; }
    public Double getAbsentDays() { return absentDays; }
    public void setAbsentDays(Double absentDays) { this.absentDays = absentDays; }
    public Double getPayableDays() { return payableDays; }
    public void setPayableDays(Double payableDays) { this.payableDays = payableDays; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public void setBasicSalary(BigDecimal basicSalary) { this.basicSalary = basicSalary; }
    public BigDecimal getHra() { return hra; }
    public void setHra(BigDecimal hra) { this.hra = hra; }
    public BigDecimal getTransportAllowance() { return transportAllowance; }
    public void setTransportAllowance(BigDecimal transportAllowance) { this.transportAllowance = transportAllowance; }
    public BigDecimal getMedicalAllowance() { return medicalAllowance; }
    public void setMedicalAllowance(BigDecimal medicalAllowance) { this.medicalAllowance = medicalAllowance; }
    public BigDecimal getSpecialAllowance() { return specialAllowance; }
    public void setSpecialAllowance(BigDecimal specialAllowance) { this.specialAllowance = specialAllowance; }
    public BigDecimal getTotalAllowances() { return totalAllowances; }
    public void setTotalAllowances(BigDecimal totalAllowances) { this.totalAllowances = totalAllowances; }
    public BigDecimal getBonuses() { return bonuses; }
    public void setBonuses(BigDecimal bonuses) { this.bonuses = bonuses; }
    public Double getOvertimeHours() { return overtimeHours; }
    public void setOvertimeHours(Double overtimeHours) { this.overtimeHours = overtimeHours; }
    public BigDecimal getOvertimePay() { return overtimePay; }
    public void setOvertimePay(BigDecimal overtimePay) { this.overtimePay = overtimePay; }
    public BigDecimal getGrossSalary() { return grossSalary; }
    public void setGrossSalary(BigDecimal grossSalary) { this.grossSalary = grossSalary; }
    public BigDecimal getProvidentFund() { return providentFund; }
    public void setProvidentFund(BigDecimal providentFund) { this.providentFund = providentFund; }
    public BigDecimal getProfessionalTax() { return professionalTax; }
    public void setProfessionalTax(BigDecimal professionalTax) { this.professionalTax = professionalTax; }
    public BigDecimal getIncomeTax() { return incomeTax; }
    public void setIncomeTax(BigDecimal incomeTax) { this.incomeTax = incomeTax; }
    public BigDecimal getOtherDeductions() { return otherDeductions; }
    public void setOtherDeductions(BigDecimal otherDeductions) { this.otherDeductions = otherDeductions; }
    public BigDecimal getUnpaidLeaveDeduction() { return unpaidLeaveDeduction; }
    public void setUnpaidLeaveDeduction(BigDecimal unpaidLeaveDeduction) { this.unpaidLeaveDeduction = unpaidLeaveDeduction; }
    public BigDecimal getAbsentDeduction() { return absentDeduction; }
    public void setAbsentDeduction(BigDecimal absentDeduction) { this.absentDeduction = absentDeduction; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(BigDecimal totalDeductions) { this.totalDeductions = totalDeductions; }
    public BigDecimal getNetSalary() { return netSalary; }
    public void setNetSalary(BigDecimal netSalary) { this.netSalary = netSalary; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getProcessedBy() { return processedBy; }
    public void setProcessedBy(String processedBy) { this.processedBy = processedBy; }
    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
}
