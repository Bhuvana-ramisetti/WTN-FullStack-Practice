package com.wtn.course.service;

import com.wtn.course.dto.AssignCourseRequest;
import com.wtn.course.dto.CourseRequest;
import com.wtn.course.dto.CourseResponse;
import com.wtn.course.dto.StudentCourseResponse;
import com.wtn.course.entity.Course;
import com.wtn.course.entity.StudentCourse;
import com.wtn.course.exception.DuplicateResourceException;
import com.wtn.course.repository.CourseRepository;
import com.wtn.course.repository.StudentCourseRepository;
import com.wtn.course.repository.StudentEventLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StudentCourseRepository studentCourseRepository;

    @Mock
    private StudentEventLogRepository eventLogRepository;

    @Mock
    private StudentVerificationService studentVerificationService;

    @InjectMocks
    private CourseService courseService;

    private Course course;

    @BeforeEach
    void setUp() {
        course = new Course();
        course.setId(1L);
        course.setCourseCode("CS401");
        course.setCourseName("Microservices with Spring Cloud");
        course.setDepartment("Computer Science");
        course.setCredits(4);
        course.setInstructor("Dr. Rao");
    }

    @Test
    void createCourse_Success() {
        CourseRequest req = new CourseRequest();
        req.setCourseCode("cs401");
        req.setCourseName("Microservices with Spring Cloud");
        req.setDepartment("Computer Science");
        req.setCredits(4);
        req.setInstructor("Dr. Rao");

        when(courseRepository.existsByCourseCodeIgnoreCase("CS401")).thenReturn(false);
        when(courseRepository.save(any(Course.class))).thenReturn(course);
        when(studentCourseRepository.countByCourseId(1L)).thenReturn(0L);

        CourseResponse resp = courseService.createCourse(req);
        assertThat(resp.getCourseCode()).isEqualTo("CS401");
        assertThat(resp.getCourseName()).isEqualTo("Microservices with Spring Cloud");
    }

    @Test
    void createCourse_DuplicateCode_ThrowsException() {
        CourseRequest req = new CourseRequest();
        req.setCourseCode("CS401");
        req.setCourseName("Duplicate");
        req.setDepartment("CSE");
        req.setCredits(3);
        req.setInstructor("Prof");

        when(courseRepository.existsByCourseCodeIgnoreCase("CS401")).thenReturn(true);

        assertThatThrownBy(() -> courseService.createCourse(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void assignCourseToStudent_Success() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentCourseRepository.existsByStudentIdAndCourseId(10L, 1L)).thenReturn(false);
        when(studentVerificationService.fetchStudentName(10L)).thenReturn("Aarav Patel");

        StudentCourse sc = new StudentCourse();
        sc.setId(5L);
        sc.setStudentId(10L);
        sc.setCourse(course);
        sc.setStatus("ENROLLED");
        when(studentCourseRepository.save(any(StudentCourse.class))).thenReturn(sc);

        StudentCourseResponse resp = courseService.assignCourseToStudent(new AssignCourseRequest(10L, 1L));
        assertThat(resp.getStudentName()).isEqualTo("Aarav Patel");
        assertThat(resp.getCourseCode()).isEqualTo("CS401");
    }
}
