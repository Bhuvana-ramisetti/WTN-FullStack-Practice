package com.wtn.student.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

@FeignClient(name = "course-service")
public interface CourseClient {

    @GetMapping("/api/courses/count")
    Map<String, Long> getCoursesCount();

    @GetMapping("/api/courses/student/{studentId}")
    List<Map<String, Object>> getCoursesForStudent(@PathVariable("studentId") Long studentId);
}
