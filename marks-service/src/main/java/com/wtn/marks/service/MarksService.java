package com.wtn.marks.service;

import com.wtn.marks.dto.MarkRequest;
import com.wtn.marks.dto.MarkResponse;
import com.wtn.marks.dto.StudentMarksSummary;
import com.wtn.marks.entity.Mark;
import com.wtn.marks.entity.StudentEventLog;
import com.wtn.marks.exception.BadRequestException;
import com.wtn.marks.exception.ResourceNotFoundException;
import com.wtn.marks.repository.MarkRepository;
import com.wtn.marks.repository.StudentEventLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class MarksService {

    private static final double PASS_PERCENTAGE = 40.0;

    private final MarkRepository markRepository;
    private final StudentEventLogRepository eventLogRepository;
    private final MarksIntegrationService integrationService;

    public MarksService(MarkRepository markRepository,
                        StudentEventLogRepository eventLogRepository,
                        MarksIntegrationService integrationService) {
        this.markRepository = markRepository;
        this.eventLogRepository = eventLogRepository;
        this.integrationService = integrationService;
    }

    public MarkResponse addMark(MarkRequest request) {
        validateMarksRange(request.getMarksObtained(), request.getMaxMarks());

        String resolvedCourseName = (request.getCourseName() != null && !request.getCourseName().isBlank())
                ? request.getCourseName().trim()
                : integrationService.fetchCourseName(request.getCourseId());

        Mark mark = new Mark();
        mark.setStudentId(request.getStudentId());
        mark.setCourseId(request.getCourseId());
        mark.setCourseName(resolvedCourseName);
        mark.setExamType(request.getExamType().trim().toUpperCase());
        mark.setMarksObtained(request.getMarksObtained());
        mark.setMaxMarks(request.getMaxMarks());
        mark.setRemarks(request.getRemarks());

        applyCalculatedFields(mark);
        return toResponse(markRepository.save(mark));
    }

    @Transactional(readOnly = true)
    public Page<MarkResponse> getAllMarks(Long studentId, Long courseId, String status, Pageable pageable) {
        Page<Mark> page;
        if (studentId != null) {
            page = markRepository.findByStudentId(studentId, pageable);
        } else if (courseId != null) {
            page = markRepository.findByCourseId(courseId, pageable);
        } else if (status != null && !status.isBlank()) {
            page = markRepository.findByStatusIgnoreCase(status.trim(), pageable);
        } else {
            page = markRepository.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public MarkResponse getMarkById(Long id) {
        Mark mark = markRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mark record not found with id: " + id));
        return toResponse(mark);
    }

    public MarkResponse updateMark(Long id, MarkRequest request) {
        validateMarksRange(request.getMarksObtained(), request.getMaxMarks());

        Mark existing = markRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mark record not found with id: " + id));

        String resolvedCourseName = (request.getCourseName() != null && !request.getCourseName().isBlank())
                ? request.getCourseName().trim()
                : integrationService.fetchCourseName(request.getCourseId());

        existing.setStudentId(request.getStudentId());
        existing.setCourseId(request.getCourseId());
        existing.setCourseName(resolvedCourseName);
        existing.setExamType(request.getExamType().trim().toUpperCase());
        existing.setMarksObtained(request.getMarksObtained());
        existing.setMaxMarks(request.getMaxMarks());
        existing.setRemarks(request.getRemarks());

        applyCalculatedFields(existing);
        return toResponse(markRepository.save(existing));
    }

    public void deleteMark(Long id) {
        Mark existing = markRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mark record not found with id: " + id));
        markRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public StudentMarksSummary getStudentMarksSummary(Long studentId) {
        List<Mark> records = markRepository.findByStudentId(studentId);
        String studentName = integrationService.fetchStudentName(studentId);

        double totalMarks = records.stream().mapToDouble(Mark::getMarksObtained).sum();
        double totalMaxMarks = records.stream().mapToDouble(Mark::getMaxMarks).sum();
        double averageMarks = records.isEmpty() ? 0.0 : totalMarks / records.size();
        double overallPercentage = totalMaxMarks == 0.0 ? 0.0 : (totalMarks / totalMaxMarks) * 100.0;

        boolean anyFail = records.stream().anyMatch(m -> "FAIL".equalsIgnoreCase(m.getStatus()));
        String overallStatus = records.isEmpty()
                ? "NO_RECORDS"
                : (anyFail || overallPercentage < PASS_PERCENTAGE ? "FAIL" : "PASS");

        StudentMarksSummary summary = new StudentMarksSummary();
        summary.setStudentId(studentId);
        summary.setStudentName(studentName);
        summary.setTotalSubjects(records.size());
        summary.setTotalMarks(roundTwo(totalMarks));
        summary.setTotalMaxMarks(roundTwo(totalMaxMarks));
        summary.setAverageMarks(roundTwo(averageMarks));
        summary.setOverallPercentage(roundTwo(overallPercentage));
        summary.setOverallGrade(records.isEmpty() ? "-" : calculateGrade(overallPercentage));
        summary.setOverallStatus(overallStatus);
        summary.setRecords(records.stream().map(this::toResponse).toList());
        return summary;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOverallSummary() {
        Double avgPct = markRepository.findOverallAveragePercentage();
        long passCount = markRepository.countByStatusIgnoreCase("PASS");
        long failCount = markRepository.countByStatusIgnoreCase("FAIL");
        long totalRecords = markRepository.count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRecords", totalRecords);
        summary.put("averagePercentage", avgPct != null ? roundTwo(avgPct) : 0.0);
        summary.put("passCount", passCount);
        summary.put("failCount", failCount);
        return summary;
    }

    @Transactional(readOnly = true)
    public List<StudentEventLog> getRecentKafkaEvents() {
        return eventLogRepository.findTop20ByOrderByReceivedAtDesc();
    }

    private void validateMarksRange(Double obtained, Double maxMarks) {
        if (obtained > maxMarks) {
            throw new BadRequestException("Marks obtained (" + obtained + ") cannot exceed maximum marks (" + maxMarks + ").");
        }
    }

    private void applyCalculatedFields(Mark mark) {
        double percentage = roundTwo((mark.getMarksObtained() / mark.getMaxMarks()) * 100.0);
        mark.setPercentage(percentage);
        mark.setGrade(calculateGrade(percentage));
        mark.setStatus(percentage >= PASS_PERCENTAGE ? "PASS" : "FAIL");
    }

    private String calculateGrade(double percentage) {
        if (percentage >= 90) return "O";
        if (percentage >= 80) return "A+";
        if (percentage >= 70) return "A";
        if (percentage >= 60) return "B+";
        if (percentage >= 50) return "B";
        if (percentage >= 40) return "C";
        return "F";
    }

    private double roundTwo(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private MarkResponse toResponse(Mark mark) {
        MarkResponse resp = new MarkResponse();
        resp.setId(mark.getId());
        resp.setStudentId(mark.getStudentId());
        resp.setCourseId(mark.getCourseId());
        resp.setCourseName(mark.getCourseName());
        resp.setExamType(mark.getExamType());
        resp.setMarksObtained(mark.getMarksObtained());
        resp.setMaxMarks(mark.getMaxMarks());
        resp.setPercentage(mark.getPercentage());
        resp.setGrade(mark.getGrade());
        resp.setStatus(mark.getStatus());
        resp.setRemarks(mark.getRemarks());
        resp.setCreatedAt(mark.getCreatedAt());
        resp.setUpdatedAt(mark.getUpdatedAt());
        return resp;
    }
}
