package com.wtn.course.dto;

import java.time.LocalDateTime;

public class CourseMaterialResponse {

    private Long id;
    private Long courseId;
    private Long studentId;
    private String uploadedByEmail;
    private String originalFilename;
    private Long fileSize;
    private LocalDateTime uploadedAt;

    public CourseMaterialResponse() {}

    public CourseMaterialResponse(Long id, Long courseId, Long studentId,
            String uploadedByEmail, String originalFilename,
            Long fileSize, LocalDateTime uploadedAt) {
        this.id = id;
        this.courseId = courseId;
        this.studentId = studentId;
        this.uploadedByEmail = uploadedByEmail;
        this.originalFilename = originalFilename;
        this.fileSize = fileSize;
        this.uploadedAt = uploadedAt;
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public Long getStudentId() { return studentId; }
    public String getUploadedByEmail() { return uploadedByEmail; }
    public String getOriginalFilename() { return originalFilename; }
    public Long getFileSize() { return fileSize; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
}