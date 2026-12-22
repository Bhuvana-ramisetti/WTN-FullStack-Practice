package com.wtn.course.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "student-service")
public interface StudentClient {

    @GetMapping("/api/students/{id}")
    Map<String, Object> getStudentById(@PathVariable("id") Long id);

    @GetMapping("/api/students/by-email")
    Map<String, Object> getStudentByEmail(@RequestParam("email") String email);
}
