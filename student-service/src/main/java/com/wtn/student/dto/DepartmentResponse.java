package com.wtn.student.dto;

import java.time.LocalDateTime;

public class DepartmentResponse {

    private Long id;
    private String code;
    private String name;
    private String headOfDepartment;
    private String description;
    private long studentCount;
    private LocalDateTime createdAt;

    public DepartmentResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getHeadOfDepartment() { return headOfDepartment; }
    public void setHeadOfDepartment(String headOfDepartment) { this.headOfDepartment = headOfDepartment; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getStudentCount() { return studentCount; }
    public void setStudentCount(long studentCount) { this.studentCount = studentCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
