
package com.wtn.course.service;

import com.wtn.course.dto.AssignCourseRequest;
import com.wtn.course.dto.CourseRequest;
import com.wtn.course.dto.CourseResponse;
import com.wtn.course.dto.StudentCourseResponse;
import com.wtn.course.entity.Course;
import com.wtn.course.entity.StudentCourse;
import com.wtn.course.entity.StudentEventLog;
import com.wtn.course.repository.CourseRepository;
import com.wtn.course.repository.StudentCourseRepository;
import com.wtn.course.repository.StudentEventLogRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final StudentCourseRepository studentCourseRepository;
    private final StudentEventLogRepository studentEventLogRepository;

    public CourseService(
            CourseRepository courseRepository,
            StudentCourseRepository studentCourseRepository,
            StudentEventLogRepository studentEventLogRepository) {

        this.courseRepository = courseRepository;
        this.studentCourseRepository = studentCourseRepository;
        this.studentEventLogRepository = studentEventLogRepository;
    }

    public CourseResponse createCourse(CourseRequest request) {

        if (courseRepository.existsByCourseCodeIgnoreCase(request.getCourseCode())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Course code already exists");
        }

        Course course = new Course();
        copyRequestToCourse(request, course);

        return mapToCourseResponse(courseRepository.save(course));
    }

    @Transactional(readOnly = true)
    public Page<CourseResponse> getAllCourses(
            String search,
            String department,
            Pageable pageable) {

        Page<Course> courses;

        if (search != null && !search.isBlank()) {
            courses = courseRepository.searchCourses(search.trim(), pageable);
        } else if (department != null && !department.isBlank()) {
            courses = courseRepository.findByDepartmentIgnoreCase(
                    department.trim(), pageable);
        } else {
            courses = courseRepository.findAll(pageable);
        }

        if (search != null && !search.isBlank()
                && department != null && !department.isBlank()) {

            List<CourseResponse> filtered = courses.getContent()
                    .stream()
                    .filter(course -> course.getDepartment() != null
                            && course.getDepartment().equalsIgnoreCase(department.trim()))
                    .map(this::mapToCourseResponse)
                    .toList();

            return new PageImpl<>(filtered, pageable, filtered.size());
        }

        return courses.map(this::mapToCourseResponse);
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getCoursesForFaculty(Long facultyUserId) {

        if (facultyUserId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Faculty user ID is required");
        }

        return courseRepository.findByFacultyUserId(facultyUserId)
                .stream()
                .map(this::mapToCourseResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourseById(Long id) {
        return mapToCourseResponse(findCourse(id));
    }

    public CourseResponse updateCourse(Long id, CourseRequest request) {

        Course course = findCourse(id);

        courseRepository.findByCourseCodeIgnoreCase(request.getCourseCode())
                .ifPresent(existing -> {
                    if (!existing.getId().equals(id)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT, "Course code already exists");
                    }
                });

        copyRequestToCourse(request, course);

        return mapToCourseResponse(courseRepository.save(course));
    }

    public void deleteCourse(Long id) {

        Course course = findCourse(id);

        List<StudentCourse> enrollments =
                studentCourseRepository.findByCourseId(id);

        studentCourseRepository.deleteAll(enrollments);
        courseRepository.delete(course);
    }

    public StudentCourseResponse assignCourseToStudent(
            AssignCourseRequest request) {

        Long studentId = request.getStudentId();
        Long courseId = request.getCourseId();

        if (studentCourseRepository.existsByStudentIdAndCourseId(
                studentId, courseId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Student is already enrolled in this course");
        }

        Course course = findCourse(courseId);

        StudentCourse enrollment = new StudentCourse();
        enrollment.setStudentId(studentId);
        enrollment.setCourse(course);
        enrollment.setStatus("ENROLLED");

        return mapToStudentCourseResponse(
                studentCourseRepository.save(enrollment));
    }

    @Transactional(readOnly = true)
    public List<StudentCourseResponse> getCoursesForStudent(Long studentId) {

        return studentCourseRepository.findByStudentId(studentId)
                .stream()
                .map(this::mapToStudentCourseResponse)
                .toList();
    }

    public void unassignCourseFromStudent(Long studentId, Long courseId) {

        if (!studentCourseRepository.existsByStudentIdAndCourseId(
                studentId, courseId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Student enrollment not found");
        }

        studentCourseRepository.deleteByStudentIdAndCourseId(
                studentId, courseId);
    }

    @Transactional(readOnly = true)
    public long getCoursesCount() {
        return courseRepository.count();
    }

    @Transactional(readOnly = true)
    public List<StudentEventLog> getRecentKafkaEvents() {
        return studentEventLogRepository.findTop20ByOrderByReceivedAtDesc();
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Course not found"));
    }

    private void copyRequestToCourse(CourseRequest request, Course course) {

        course.setCourseCode(request.getCourseCode().trim());
        course.setCourseName(request.getCourseName().trim());
        course.setDepartment(request.getDepartment().trim());
        course.setCredits(request.getCredits());
        course.setInstructor(request.getInstructor().trim());
        course.setFacultyUserId(request.getFacultyUserId());
        course.setDescription(request.getDescription());
    }

    private CourseResponse mapToCourseResponse(Course course) {

        CourseResponse response = new CourseResponse();

        response.setId(course.getId());
        response.setCourseCode(course.getCourseCode());
        response.setCourseName(course.getCourseName());
        response.setDepartment(course.getDepartment());
        response.setCredits(course.getCredits());
        response.setInstructor(course.getInstructor());
        response.setFacultyUserId(course.getFacultyUserId());
        response.setDescription(course.getDescription());
        response.setEnrolledStudentsCount(
                studentCourseRepository.countByCourseId(course.getId()));
        response.setCreatedAt(course.getCreatedAt());

        return response;
    }

    private StudentCourseResponse mapToStudentCourseResponse(
            StudentCourse enrollment) {

        Course course = enrollment.getCourse();

        StudentCourseResponse response = new StudentCourseResponse();

        response.setId(enrollment.getId());
        response.setStudentId(enrollment.getStudentId());
        response.setStudentName(null);
        response.setCourseId(course.getId());
        response.setCourseCode(course.getCourseCode());
        response.setCourseName(course.getCourseName());
        response.setDepartment(course.getDepartment());
        response.setCredits(course.getCredits());
        response.setInstructor(course.getInstructor());
        response.setStatus(enrollment.getStatus());
        response.setEnrolledAt(enrollment.getEnrolledAt());

        return response;
    }
}
