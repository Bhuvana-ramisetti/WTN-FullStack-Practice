package com.wtn.student.dto;

import java.util.List;
import java.util.Map;

public class DashboardStatsResponse {

    private long totalStudents;
    private long totalCourses;
    private long totalDepartments;
    private double averageMarks;
    private long passCount;
    private long failCount;
    private Map<String, Long> studentsByDepartment;
    private List<StudentResponse> recentStudents;
    private boolean courseServiceAvailable;
    private boolean marksServiceAvailable;

    public DashboardStatsResponse() {}

    public long getTotalStudents() { return totalStudents; }
    public void setTotalStudents(long totalStudents) { this.totalStudents = totalStudents; }

    public long getTotalCourses() { return totalCourses; }
    public void setTotalCourses(long totalCourses) { this.totalCourses = totalCourses; }

    public long getTotalDepartments() { return totalDepartments; }
    public void setTotalDepartments(long totalDepartments) { this.totalDepartments = totalDepartments; }

    public double getAverageMarks() { return averageMarks; }
    public void setAverageMarks(double averageMarks) { this.averageMarks = averageMarks; }

    public long getPassCount() { return passCount; }
    public void setPassCount(long passCount) { this.passCount = passCount; }

    public long getFailCount() { return failCount; }
    public void setFailCount(long failCount) { this.failCount = failCount; }

    public Map<String, Long> getStudentsByDepartment() { return studentsByDepartment; }
    public void setStudentsByDepartment(Map<String, Long> studentsByDepartment) { this.studentsByDepartment = studentsByDepartment; }

    public List<StudentResponse> getRecentStudents() { return recentStudents; }
    public void setRecentStudents(List<StudentResponse> recentStudents) { this.recentStudents = recentStudents; }

    public boolean isCourseServiceAvailable() { return courseServiceAvailable; }
    public void setCourseServiceAvailable(boolean courseServiceAvailable) { this.courseServiceAvailable = courseServiceAvailable; }

    public boolean isMarksServiceAvailable() { return marksServiceAvailable; }
    public void setMarksServiceAvailable(boolean marksServiceAvailable) { this.marksServiceAvailable = marksServiceAvailable; }
}
