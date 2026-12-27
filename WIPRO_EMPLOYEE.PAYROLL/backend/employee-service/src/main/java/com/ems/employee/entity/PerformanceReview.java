package com.ems.employee.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "performance_reviews", indexes = {
        @Index(name = "idx_perf_emp", columnList = "employee_id"),
        @Index(name = "idx_perf_dept", columnList = "department_id"),
        @Index(name = "idx_perf_period", columnList = "review_year,review_month")
})
public class PerformanceReview {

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

    @Column(length = 100)
    private String departmentName;

    private Long reviewerId;

    @Column(length = 150)
    private String reviewerName;

    private Integer reviewMonth;

    @Column(nullable = false)
    private Integer reviewYear;

    @Column(nullable = false, length = 20)
    private String periodType = "MONTHLY"; // MONTHLY or YEARLY

    @Column(nullable = false)
    private Double rating; // 1.0 - 5.0

    private Double productivityScore; // 0 - 100
    private Double attendanceScore;   // 0 - 100
    private Double qualityScore;      // 0 - 100
    private Double teamworkScore;     // 0 - 100

    @Column(length = 500)
    private String strengths;

    @Column(length = 500)
    private String improvements;

    @Column(length = 1000)
    private String feedback;

    @Column(nullable = false, length = 20)
    private String status = "PUBLISHED";

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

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
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public Long getReviewerId() { return reviewerId; }
    public void setReviewerId(Long reviewerId) { this.reviewerId = reviewerId; }
    public String getReviewerName() { return reviewerName; }
    public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
    public Integer getReviewMonth() { return reviewMonth; }
    public void setReviewMonth(Integer reviewMonth) { this.reviewMonth = reviewMonth; }
    public Integer getReviewYear() { return reviewYear; }
    public void setReviewYear(Integer reviewYear) { this.reviewYear = reviewYear; }
    public String getPeriodType() { return periodType; }
    public void setPeriodType(String periodType) { this.periodType = periodType; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
    public Double getProductivityScore() { return productivityScore; }
    public void setProductivityScore(Double productivityScore) { this.productivityScore = productivityScore; }
    public Double getAttendanceScore() { return attendanceScore; }
    public void setAttendanceScore(Double attendanceScore) { this.attendanceScore = attendanceScore; }
    public Double getQualityScore() { return qualityScore; }
    public void setQualityScore(Double qualityScore) { this.qualityScore = qualityScore; }
    public Double getTeamworkScore() { return teamworkScore; }
    public void setTeamworkScore(Double teamworkScore) { this.teamworkScore = teamworkScore; }
    public String getStrengths() { return strengths; }
    public void setStrengths(String strengths) { this.strengths = strengths; }
    public String getImprovements() { return improvements; }
    public void setImprovements(String improvements) { this.improvements = improvements; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
