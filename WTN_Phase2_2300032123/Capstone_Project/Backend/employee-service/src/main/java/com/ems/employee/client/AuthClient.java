package com.ems.employee.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Map;

@FeignClient(name = "AUTH-SERVICE")
public interface AuthClient {
    @PostMapping("/api/auth/admin/create-user")
    Map<String, Object> createUser(@RequestBody Map<String, Object> request);

    @PutMapping("/api/auth/internal/employee/{employeeId}/status")
    void syncStatus(@PathVariable("employeeId") Long employeeId, @RequestParam("active") boolean active);

    @PutMapping("/api/auth/internal/employee/{employeeId}/department")
    void syncDepartment(@PathVariable("employeeId") Long employeeId, @RequestParam("departmentId") Long departmentId);
}
