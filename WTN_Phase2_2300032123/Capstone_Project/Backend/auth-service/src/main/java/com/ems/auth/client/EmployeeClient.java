package com.ems.auth.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@FeignClient(name = "EMPLOYEE-SERVICE")
public interface EmployeeClient {

    @PostMapping("/api/employees/internal/sync")
    Map<String, Object> syncEmployee(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> payload
    );

    @PutMapping("/api/employees/internal/{employeeId}/role")
    void syncRole(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("employeeId") Long employeeId,
            @RequestParam("role") String role
    );

    @PutMapping("/api/employees/internal/{employeeId}/status")
    void syncStatus(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("employeeId") Long employeeId,
            @RequestParam("status") String status
    );

    @PutMapping("/api/employees/internal/{employeeId}/department")
    void syncDepartment(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable("employeeId") Long employeeId,
            @RequestParam("departmentId") Long departmentId
    );
}
