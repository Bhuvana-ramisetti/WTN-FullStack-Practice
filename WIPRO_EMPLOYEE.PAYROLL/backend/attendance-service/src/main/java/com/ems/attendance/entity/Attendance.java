package com.ems.attendance.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "attendance", uniqueConstraints = {
        @UniqueConstraint(name = "uk_att_emp_date", columnNames = {"employee_id", "attendance_date"})
}, indexes = {
        @Index(name = "idx_att_emp", columnList = "employee_id"),
        @Index(name = "idx_att_date", columnList = "attendance_date"),
        @Index(name = "idx_att_dept", columnList = "department_id")
})
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long employeeId;

    @Column(length = 150)
    private String employeeName;

    @Column(length = 30)
    private String employeeCode;

    private Long departmentId;

    @Column(name = "manager_id")
    private Long managerId;

    @Column(nullable = false)
    private LocalDate attendanceDate;

    private LocalTime checkInTime;
    private LocalTime checkOutTime;

    private Double workingHours = 0.0;

    private Integer requiredMinutes = 480;    // 8 hours standard
    private Integer breakMinutes = 0;         // Break time excluded from working hours
    private Integer actualWorkingMinutes = 0;
    private Integer remainingMinutes = 480;
    private Integer shortfallMinutes = 0;
    private Integer overtimeMinutes = 0;

    @Column(length = 10)
    private String workingHoursFormatted = "00:00";

    @Column(length = 10)
    private String remainingHoursFormatted = "08:00";

    @Column(length = 10)
    private String shortfallHoursFormatted = "00:00";

    @Column(length = 10)
    private String overtimeHoursFormatted = "00:00";

    @Column(length = 20)
    private String workStatus = "PENDING"; // IN_PROGRESS, COMPLETED, SHORTFALL, OVERTIME, ON_LEAVE, ABSENT

    @Column(nullable = false, length = 20)
    private String status; // PRESENT, ABSENT, HALF_DAY, LATE, ON_LEAVE

    @Column(length = 300)
    private String notes;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); updatedAt = LocalDateTime.now(); }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public Long getManagerId() { return managerId; }
    public void setManagerId(Long managerId) { this.managerId = managerId; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }
    public LocalTime getCheckInTime() { return checkInTime; }
    public void setCheckInTime(LocalTime checkInTime) { this.checkInTime = checkInTime; }
    public LocalTime getCheckOutTime() { return checkOutTime; }
    public void setCheckOutTime(LocalTime checkOutTime) { this.checkOutTime = checkOutTime; }
    public Double getWorkingHours() { return workingHours; }
    public void setWorkingHours(Double workingHours) { this.workingHours = workingHours; }
    public Integer getRequiredMinutes() { return requiredMinutes; }
    public void setRequiredMinutes(Integer requiredMinutes) { this.requiredMinutes = requiredMinutes; }
    public Integer getBreakMinutes() { return breakMinutes; }
    public void setBreakMinutes(Integer breakMinutes) { this.breakMinutes = breakMinutes; }
    public Integer getActualWorkingMinutes() { return actualWorkingMinutes; }
    public void setActualWorkingMinutes(Integer actualWorkingMinutes) { this.actualWorkingMinutes = actualWorkingMinutes; }
    public Integer getRemainingMinutes() { return remainingMinutes; }
    public void setRemainingMinutes(Integer remainingMinutes) { this.remainingMinutes = remainingMinutes; }
    public Integer getShortfallMinutes() { return shortfallMinutes; }
    public void setShortfallMinutes(Integer shortfallMinutes) { this.shortfallMinutes = shortfallMinutes; }
    public Integer getOvertimeMinutes() { return overtimeMinutes; }
    public void setOvertimeMinutes(Integer overtimeMinutes) { this.overtimeMinutes = overtimeMinutes; }
    public String getWorkingHoursFormatted() { return workingHoursFormatted; }
    public void setWorkingHoursFormatted(String workingHoursFormatted) { this.workingHoursFormatted = workingHoursFormatted; }
    public String getRemainingHoursFormatted() { return remainingHoursFormatted; }
    public void setRemainingHoursFormatted(String remainingHoursFormatted) { this.remainingHoursFormatted = remainingHoursFormatted; }
    public String getShortfallHoursFormatted() { return shortfallHoursFormatted; }
    public void setShortfallHoursFormatted(String shortfallHoursFormatted) { this.shortfallHoursFormatted = shortfallHoursFormatted; }
    public String getOvertimeHoursFormatted() { return overtimeHoursFormatted; }
    public void setOvertimeHoursFormatted(String overtimeHoursFormatted) { this.overtimeHoursFormatted = overtimeHoursFormatted; }
    public String getWorkStatus() { return workStatus; }
    public void setWorkStatus(String workStatus) { this.workStatus = workStatus; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
