package com.wtn.course.dto;

import java.time.LocalDateTime;

public class CourseResponse {

    private Long id;
    private String courseCode;
    private String courseName;
    private String department;
    private Integer credits;
    private String instructor;
    private Long facultyUserId;
    private String description;
    private long enrolledStudentsCount;
    private LocalDateTime createdAt;

    public CourseResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Integer getCredits() { return credits; }
    public void setCredits(Integer credits) { this.credits = credits; }

    public String getInstructor() { return instructor; }
    public void setInstructor(String instructor) { this.instructor = instructor; }

    public Long getFacultyUserId() { return facultyUserId; }
    public void setFacultyUserId(Long facultyUserId) { this.facultyUserId = facultyUserId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getEnrolledStudentsCount() { return enrolledStudentsCount; }
    public void setEnrolledStudentsCount(long enrolledStudentsCount) { this.enrolledStudentsCount = enrolledStudentsCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
