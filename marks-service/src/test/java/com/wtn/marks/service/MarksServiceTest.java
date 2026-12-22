package com.wtn.marks.service;

import com.wtn.marks.dto.MarkRequest;
import com.wtn.marks.dto.MarkResponse;
import com.wtn.marks.dto.StudentMarksSummary;
import com.wtn.marks.entity.Mark;
import com.wtn.marks.exception.BadRequestException;
import com.wtn.marks.repository.MarkRepository;
import com.wtn.marks.repository.StudentEventLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarksServiceTest {

    @Mock
    private MarkRepository markRepository;

    @Mock
    private StudentEventLogRepository eventLogRepository;

    @Mock
    private MarksIntegrationService integrationService;

    @InjectMocks
    private MarksService marksService;

    @Test
    void addMark_CalculatesPassAndGradeCorrectly() {
        MarkRequest req = new MarkRequest();
        req.setStudentId(1L);
        req.setCourseId(1L);
        req.setCourseName("Spring Boot");
        req.setExamType("FINAL");
        req.setMarksObtained(85.0);
        req.setMaxMarks(100.0);

        when(markRepository.save(any(Mark.class))).thenAnswer(inv -> {
            Mark m = inv.getArgument(0);
            m.setId(1L);
            return m;
        });

        MarkResponse resp = marksService.addMark(req);

        assertThat(resp.getPercentage()).isEqualTo(85.0);
        assertThat(resp.getGrade()).isEqualTo("A+");
        assertThat(resp.getStatus()).isEqualTo("PASS");
    }

    @Test
    void addMark_MarksExceedMax_ThrowsBadRequest() {
        MarkRequest req = new MarkRequest();
        req.setStudentId(1L);
        req.setCourseId(1L);
        req.setExamType("FINAL");
        req.setMarksObtained(110.0);
        req.setMaxMarks(100.0);

        assertThatThrownBy(() -> marksService.addMark(req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getStudentMarksSummary_CalculatesTotalAverageAndFailStatus() {
        Mark m1 = new Mark();
        m1.setId(1L);
        m1.setStudentId(1L);
        m1.setCourseId(1L);
        m1.setCourseName("Java");
        m1.setMarksObtained(80.0);
        m1.setMaxMarks(100.0);
        m1.setPercentage(80.0);
        m1.setGrade("A+");
        m1.setStatus("PASS");

        Mark m2 = new Mark();
        m2.setId(2L);
        m2.setStudentId(1L);
        m2.setCourseId(2L);
        m2.setCourseName("Networks");
        m2.setMarksObtained(30.0);
        m2.setMaxMarks(100.0);
        m2.setPercentage(30.0);
        m2.setGrade("F");
        m2.setStatus("FAIL");

        when(markRepository.findByStudentId(1L)).thenReturn(List.of(m1, m2));
        when(integrationService.fetchStudentName(1L)).thenReturn("Aarav Patel");

        StudentMarksSummary summary = marksService.getStudentMarksSummary(1L);

        assertThat(summary.getTotalMarks()).isEqualTo(110.0);
        assertThat(summary.getAverageMarks()).isEqualTo(55.0);
        assertThat(summary.getOverallStatus()).isEqualTo("FAIL");
    }
}
