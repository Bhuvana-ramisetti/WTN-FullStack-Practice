package com.wtn.student.dto;

import jakarta.validation.constraints.*;

public class StudentRequest {

    @Size(max = 30, message = "Student ID code cannot exceed 30 characters")
    private String studentCode;

    @NotBlank(message = "Student name is required")
    @Size(min = 2, max = 120, message = "Student name must be between 2 and 120 characters")
    private String name;

    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department cannot exceed 100 characters")
    private String department;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;

    @NotNull(message = "Marks are required")
    @DecimalMin(value = "0.0", message = "Marks cannot be negative")
    @DecimalMax(value = "100.0", message = "Marks cannot exceed 100")
    private Double marks;

    @Pattern(regexp = "^$|^[+0-9\\-\\s]{7,20}$", message = "Phone number format is invalid")
    private String phone;

    private String status = "ACTIVE";

    public StudentRequest() {}

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Double getMarks() { return marks; }
    public void setMarks(Double marks) { this.marks = marks; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
