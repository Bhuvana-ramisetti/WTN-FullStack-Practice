package com.wtn.student.service;

import com.wtn.student.dto.StudentEvent;
import com.wtn.student.dto.StudentRequest;
import com.wtn.student.dto.StudentResponse;
import com.wtn.student.entity.Student;
import com.wtn.student.exception.DuplicateResourceException;
import com.wtn.student.exception.ResourceNotFoundException;
import com.wtn.student.kafka.StudentEventProducer;
import com.wtn.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private StudentEventProducer studentEventProducer;

    @InjectMocks
    private StudentService studentService;

    private Student sampleStudent;
    private StudentRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleStudent = new Student();
        sampleStudent.setId(1L);
        sampleStudent.setStudentCode("WTN-2026-001");
        sampleStudent.setName("Aarav Patel");
        sampleStudent.setDepartment("Computer Science");
        sampleStudent.setEmail("aarav.patel@student.edu");
        sampleStudent.setMarks(88.5);
        sampleStudent.setStatus("ACTIVE");

        sampleRequest = new StudentRequest();
        sampleRequest.setStudentCode("WTN-2026-001");
        sampleRequest.setName("Aarav Patel");
        sampleRequest.setDepartment("Computer Science");
        sampleRequest.setEmail("aarav.patel@student.edu");
        sampleRequest.setMarks(88.5);
    }

    @Test
    void createStudent_Success_PublishesKafkaEvent() {
        when(studentRepository.existsByEmailIgnoreCase("aarav.patel@student.edu")).thenReturn(false);
        when(studentRepository.existsByStudentCodeIgnoreCase("WTN-2026-001")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenReturn(sampleStudent);

        StudentResponse response = studentService.createStudent(sampleRequest);

        assertThat(response.getName()).isEqualTo("Aarav Patel");
        assertThat(response.getStudentCode()).isEqualTo("WTN-2026-001");
        verify(studentEventProducer, times(1)).publishStudentEvent(any(StudentEvent.class));
    }

    @Test
    void createStudent_DuplicateEmail_ThrowsConflict() {
        when(studentRepository.existsByEmailIgnoreCase("aarav.patel@student.edu")).thenReturn(true);

        assertThatThrownBy(() -> studentService.createStudent(sampleRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");

        verify(studentRepository, never()).save(any());
    }

    @Test
    void getStudentById_NotFound_ThrowsException() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.getStudentById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAllStudents_WithSearch_ReturnsPagedResults() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(studentRepository.searchStudents("Aarav", pageable))
                .thenReturn(new PageImpl<>(List.of(sampleStudent)));

        Page<StudentResponse> result = studentService.getAllStudents("Aarav", null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("aarav.patel@student.edu");
    }

    @Test
    void deleteStudent_Success_PublishesDeleteEvent() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(sampleStudent));

        studentService.deleteStudent(1L);

        verify(studentRepository, times(1)).delete(sampleStudent);
        verify(studentEventProducer, times(1)).publishStudentEvent(any(StudentEvent.class));
    }
}
