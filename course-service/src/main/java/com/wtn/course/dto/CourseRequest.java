
package com.wtn.course.dto;

import jakarta.validation.constraints.*;

public class CourseRequest {

    @NotBlank(message = "Course code is required")
    @Size(min = 2, max = 20)
    private String courseCode;

    @NotBlank(message = "Course name is required")
    @Size(min = 2, max = 150)
    private String courseName;

    @NotBlank(message = "Department is required")
    @Size(max = 100)
    private String department;

    @NotNull(message = "Credits are required")
    @Min(1)
    @Max(10)
    private Integer credits;

    @NotBlank(message = "Instructor name is required")
    @Size(max = 120)
    private String instructor;

    private Long facultyUserId;

    @Size(max = 500)
    private String description;

    public CourseRequest() {}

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
}
