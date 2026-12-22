
package com.wtn.course.controller;

import com.wtn.course.entity.CourseMaterial;
import com.wtn.course.service.CourseMaterialService;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/courses")
public class CourseMaterialController {

    private final CourseMaterialService materialService;

    public CourseMaterialController(CourseMaterialService materialService) {
        this.materialService = materialService;
    }

    // Student and Faculty PDF Upload
    @PostMapping(
            value = "/{courseId}/materials",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> upload(
            @PathVariable Long courseId,
            @RequestHeader("X-Auth-Role") String role,
            @RequestHeader("X-Auth-User-Id") Long userId,
            @RequestHeader("X-Auth-Email") String email,
            @RequestParam("file") MultipartFile file) throws IOException {

        if (!"STUDENT".equalsIgnoreCase(role)
                && !"FACULTY".equalsIgnoreCase(role)) {

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only students and faculty can upload PDFs.");
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        materialService.upload(
                                courseId,
                                role,
                                userId,
                                email,
                                file
                        )
                );
    }

    // View Subject Materials
    @GetMapping("/{courseId}/materials")
    public ResponseEntity<?> getMaterials(
            @PathVariable Long courseId,
            @RequestHeader("X-Auth-Role") String role,
            @RequestHeader("X-Auth-User-Id") Long userId,
            @RequestHeader("X-Auth-Email") String email) {

        return ResponseEntity.ok(
                materialService.getMaterials(
                        courseId,
                        role,
                        userId,
                        email
                )
        );
    }

    // Download PDF
    @GetMapping("/materials/{materialId}/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long materialId,
            @RequestHeader("X-Auth-Role") String role,
            @RequestHeader("X-Auth-User-Id") Long userId,
            @RequestHeader("X-Auth-Email") String email) throws IOException {

        Path path = materialService.getDownloadPath(
                materialId,
                role,
                userId,
                email
        );

        CourseMaterial material =
                materialService.getMaterial(materialId);

        Resource resource = new FileSystemResource(path);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(material.getOriginalFilename())
                                .build()
                                .toString()
                )
                .body(resource);
    }
}
