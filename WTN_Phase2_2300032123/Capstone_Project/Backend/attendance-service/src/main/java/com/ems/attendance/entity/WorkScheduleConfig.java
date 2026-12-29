package com.ems.attendance.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "work_schedule_config")
public class WorkScheduleConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer requiredDailyMinutes = 480; // 8 hours = 480 minutes

    @Column(nullable = false)
    private Integer defaultBreakMinutes = 60; // 1 hour break

    @Column(nullable = false)
    private Boolean breakTrackingEnabled = true;

    @Column(nullable = false)
    private LocalTime shiftStartTime = LocalTime.of(9, 0);

    @Column(nullable = false)
    private LocalTime shiftEndTime = LocalTime.of(18, 0);

    @Column(nullable = false)
    private Integer lateThresholdMinutes = 30; // after 09:30

    private LocalDateTime updatedAt;

    @Column(length = 120)
    private String updatedBy;

    @PrePersist
    @PreUpdate
    protected void touch() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getRequiredDailyMinutes() { return requiredDailyMinutes; }
    public void setRequiredDailyMinutes(Integer requiredDailyMinutes) { this.requiredDailyMinutes = requiredDailyMinutes; }
    public Integer getDefaultBreakMinutes() { return defaultBreakMinutes; }
    public void setDefaultBreakMinutes(Integer defaultBreakMinutes) { this.defaultBreakMinutes = defaultBreakMinutes; }
    public Boolean getBreakTrackingEnabled() { return breakTrackingEnabled; }
    public void setBreakTrackingEnabled(Boolean breakTrackingEnabled) { this.breakTrackingEnabled = breakTrackingEnabled; }
    public LocalTime getShiftStartTime() { return shiftStartTime; }
    public void setShiftStartTime(LocalTime shiftStartTime) { this.shiftStartTime = shiftStartTime; }
    public LocalTime getShiftEndTime() { return shiftEndTime; }
    public void setShiftEndTime(LocalTime shiftEndTime) { this.shiftEndTime = shiftEndTime; }
    public Integer getLateThresholdMinutes() { return lateThresholdMinutes; }
    public void setLateThresholdMinutes(Integer lateThresholdMinutes) { this.lateThresholdMinutes = lateThresholdMinutes; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}
