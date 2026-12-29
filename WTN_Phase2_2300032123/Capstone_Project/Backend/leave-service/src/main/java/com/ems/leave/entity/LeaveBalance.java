package com.ems.leave.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "leave_balances", uniqueConstraints = {
        @UniqueConstraint(name = "uk_leave_bal_emp_year", columnNames = {"employee_id", "leave_year"})
})
public class LeaveBalance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long employeeId;

    @Column(nullable = false)
    private Integer leaveYear;

    private Integer paidTotal = 18;
    private Integer paidUsed = 0;

    private Integer sickTotal = 10;
    private Integer sickUsed = 0;

    private Integer casualTotal = 8;
    private Integer casualUsed = 0;

    private Integer unpaidUsed = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public Integer getLeaveYear() { return leaveYear; }
    public void setLeaveYear(Integer leaveYear) { this.leaveYear = leaveYear; }
    public Integer getPaidTotal() { return paidTotal; }
    public void setPaidTotal(Integer paidTotal) { this.paidTotal = paidTotal; }
    public Integer getPaidUsed() { return paidUsed; }
    public void setPaidUsed(Integer paidUsed) { this.paidUsed = paidUsed; }
    public Integer getSickTotal() { return sickTotal; }
    public void setSickTotal(Integer sickTotal) { this.sickTotal = sickTotal; }
    public Integer getSickUsed() { return sickUsed; }
    public void setSickUsed(Integer sickUsed) { this.sickUsed = sickUsed; }
    public Integer getCasualTotal() { return casualTotal; }
    public void setCasualTotal(Integer casualTotal) { this.casualTotal = casualTotal; }
    public Integer getCasualUsed() { return casualUsed; }
    public void setCasualUsed(Integer casualUsed) { this.casualUsed = casualUsed; }
    public Integer getUnpaidUsed() { return unpaidUsed; }
    public void setUnpaidUsed(Integer unpaidUsed) { this.unpaidUsed = unpaidUsed; }
}
