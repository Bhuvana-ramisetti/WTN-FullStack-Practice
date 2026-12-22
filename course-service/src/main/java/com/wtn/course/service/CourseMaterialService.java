
package com.wtn.course.service;

import com.wtn.course.dto.CourseMaterialResponse;
import com.wtn.course.entity.Course;
import com.wtn.course.entity.CourseMaterial;
import com.wtn.course.exception.ResourceNotFoundException;
import com.wtn.course.repository.CourseMaterialRepository;
import com.wtn.course.repository.CourseRepository;
import com.wtn.course.repository.StudentCourseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class CourseMaterialService {

    private final CourseMaterialRepository materialRepository;
    private final CourseRepository courseRepository;
    private final StudentCourseRepository studentCourseRepository;
    private final StudentVerificationService studentVerificationService;
    private final Path uploadDirectory;

    public CourseMaterialService(
            CourseMaterialRepository materialRepository,
            CourseRepository courseRepository,
            StudentCourseRepository studentCourseRepository,
            StudentVerificationService studentVerificationService,
            @Value("${app.upload-dir:./uploads/course-materials}") String uploadDir) {

        this.materialRepository = materialRepository;
        this.courseRepository = courseRepository;
        this.studentCourseRepository = studentCourseRepository;
        this.studentVerificationService = studentVerificationService;
        this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public CourseMaterialResponse upload(
            Long courseId,
            String role,
            Long userId,
            String email,
            MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a PDF file.");
        }

        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("PDF must not exceed 10 MB.");
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || !originalName.toLowerCase().endsWith(".pdf")
                || (file.getContentType() != null
                && !file.getContentType().equalsIgnoreCase("application/pdf"))) {
            throw new IllegalArgumentException("Only PDF files are allowed.");
        }

        byte[] bytes = file.getBytes();

        if (bytes.length < 5 || bytes[0] != '%'
                || bytes[1] != 'P' || bytes[2] != 'D'
                || bytes[3] != 'F' || bytes[4] != '-') {
            throw new IllegalArgumentException("Invalid PDF file.");
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        Long studentId = null;

        if ("STUDENT".equalsIgnoreCase(role)) {

            studentId = studentVerificationService.fetchStudentIdByEmail(email);

            if (!studentCourseRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not enrolled in this subject."
                );
            }

        } else if ("FACULTY".equalsIgnoreCase(role)) {

            if (course.getFacultyUserId() == null
                    || !course.getFacultyUserId().equals(userId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This subject is not assigned to you."
                );
            }

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only students and assigned faculty can upload PDFs."
            );
        }

        Files.createDirectories(uploadDirectory);

        String storedName = UUID.randomUUID() + ".pdf";
        Path destination = uploadDirectory.resolve(storedName).normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid file path.");
        }

        Files.write(destination, bytes);

        CourseMaterial material = new CourseMaterial();
        material.setCourseId(course.getId());
        material.setStudentId(studentId);
        material.setUploadedByUserId(userId);
        material.setUploadedByEmail(email);
        material.setOriginalFilename(
                Paths.get(originalName).getFileName().toString()
        );
        material.setStoredFilename(storedName);
        material.setContentType("application/pdf");
        material.setFileSize(file.getSize());

        try {
            return toResponse(materialRepository.save(material));
        } catch (RuntimeException ex) {
            Files.deleteIfExists(destination);
            throw ex;
        }
    }

    public List<CourseMaterialResponse> getMaterials(
            Long courseId, String role, Long userId, String email) {

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        if ("FACULTY".equalsIgnoreCase(role)) {

            if (course.getFacultyUserId() == null
                    || !course.getFacultyUserId().equals(userId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This subject is not assigned to you."
                );
            }

        } else if ("STUDENT".equalsIgnoreCase(role)) {

            Long studentId = studentVerificationService.fetchStudentIdByEmail(email);

            if (!studentCourseRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not enrolled in this subject."
                );
            }

        } else if (!"ADMIN".equalsIgnoreCase(role)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }

        return materialRepository.findByCourseIdOrderByUploadedAtDesc(courseId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public Path getDownloadPath(
            Long materialId, String role, Long userId, String email) throws IOException {

        CourseMaterial material = materialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("PDF not found."));

        Course course = courseRepository.findById(material.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        if ("STUDENT".equalsIgnoreCase(role)) {

            Long studentId = studentVerificationService.fetchStudentIdByEmail(email);

            if (!studentCourseRepository.existsByStudentIdAndCourseId(
                    studentId, material.getCourseId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not enrolled in this subject."
                );
            }

        } else if ("FACULTY".equalsIgnoreCase(role)) {

            if (course.getFacultyUserId() == null
                    || !course.getFacultyUserId().equals(userId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This subject is not assigned to you."
                );
            }

        } else if (!"ADMIN".equalsIgnoreCase(role)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }

        Path path = uploadDirectory.resolve(material.getStoredFilename()).normalize();

        if (!path.startsWith(uploadDirectory) || !Files.exists(path)) {
            throw new ResourceNotFoundException("PDF file not found on server.");
        }

        return path;
    }

    public CourseMaterial getMaterial(Long materialId) {
        return materialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("PDF not found."));
    }

    private CourseMaterialResponse toResponse(CourseMaterial material) {
        return new CourseMaterialResponse(
                material.getId(),
                material.getCourseId(),
                material.getStudentId(),
                material.getUploadedByEmail(),
                material.getOriginalFilename(),
                material.getFileSize(),
                material.getUploadedAt()
        );
    }
}
