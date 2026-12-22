package com.wtn.student.dto;

import java.time.LocalDateTime;

public class StudentEvent {

    private String eventId;
    private String eventType;
    private Long studentId;
    private String studentCode;
    private String studentName;
    private String email;
    private String department;
    private Double marks;
    private LocalDateTime timestamp;

    public StudentEvent() {}

    public StudentEvent(String eventId, String eventType, Long studentId, String studentCode,
                        String studentName, String email, String department, Double marks, LocalDateTime timestamp) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.studentId = studentId;
        this.studentCode = studentCode;
        this.studentName = studentName;
        this.email = email;
        this.department = department;
        this.marks = marks;
        this.timestamp = timestamp;
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getStudentCode() { return studentCode; }
    public void setStudentCode(String studentCode) { this.studentCode = studentCode; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Double getMarks() { return marks; }
    public void setMarks(Double marks) { this.marks = marks; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
