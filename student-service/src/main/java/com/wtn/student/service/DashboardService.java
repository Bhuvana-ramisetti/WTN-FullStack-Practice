package com.wtn.student.service;

import com.wtn.student.dto.DashboardStatsResponse;
import com.wtn.student.dto.StudentResponse;
import com.wtn.student.entity.Department;
import com.wtn.student.repository.DepartmentRepository;
import com.wtn.student.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final StudentRepository studentRepository;
    private final DepartmentRepository departmentRepository;
    private final StudentService studentService;
    private final RemoteIntegrationService remoteIntegrationService;

    public DashboardService(StudentRepository studentRepository,
                            DepartmentRepository departmentRepository,
                            StudentService studentService,
                            RemoteIntegrationService remoteIntegrationService) {
        this.studentRepository = studentRepository;
        this.departmentRepository = departmentRepository;
        this.studentService = studentService;
        this.remoteIntegrationService = remoteIntegrationService;
    }

    public DashboardStatsResponse getDashboardStats() {
        DashboardStatsResponse stats = new DashboardStatsResponse();

        long totalStudents = studentRepository.count();
        long totalDepartments = departmentRepository.count();
        Double avgMarks = studentRepository.findAverageMarks();
        long passCount = studentRepository.countByMarksGreaterThanEqual(40.0);
        long failCount = studentRepository.countByMarksLessThan(40.0);

        Map<String, Long> byDepartment = new LinkedHashMap<>();
        List<Department> departments = departmentRepository.findAll();
        for (Department dept : departments) {
            byDepartment.put(dept.getName(), studentRepository.countByDepartmentIgnoreCase(dept.getName()));
        }

        List<StudentResponse> recentStudents = studentRepository.findTop5ByOrderByCreatedAtDesc()
                .stream()
                .map(studentService::toResponse)
                .toList();

        Map<String, Object> courseInfo = remoteIntegrationService.getCourseCountSafe();
        long totalCourses = ((Number) courseInfo.getOrDefault("count", 0L)).longValue();
        boolean courseAvailable = Boolean.TRUE.equals(courseInfo.get("available"));

        Map<String, Object> marksInfo = remoteIntegrationService.getOverallMarksSummarySafe();
        boolean marksAvailable = Boolean.TRUE.equals(marksInfo.get("available"));

        stats.setTotalStudents(totalStudents);
        stats.setTotalDepartments(totalDepartments);
        stats.setTotalCourses(totalCourses);
        stats.setAverageMarks(avgMarks != null ? Math.round(avgMarks * 100.0) / 100.0 : 0.0);
        stats.setPassCount(passCount);
        stats.setFailCount(failCount);
        stats.setStudentsByDepartment(byDepartment);
        stats.setRecentStudents(recentStudents);
        stats.setCourseServiceAvailable(courseAvailable);
        stats.setMarksServiceAvailable(marksAvailable);

        return stats;
    }

    public Map<String, Object> getStudentFullDetails(Long studentId) {
        StudentResponse student = studentService.getStudentById(studentId);
        List<Map<String, Object>> courses = remoteIntegrationService.getStudentCoursesSafe(studentId);
        Map<String, Object> marksSummary = remoteIntegrationService.getStudentMarksSummarySafe(studentId);

        Map<String, Object> fullDetails = new LinkedHashMap<>();
        fullDetails.put("student", student);
        fullDetails.put("enrolledCourses", courses);
        fullDetails.put("marksSummary", marksSummary);
        return fullDetails;
    }
}
