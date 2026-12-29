package com.ems.department.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
import java.util.Map;

@FeignClient(name = "EMPLOYEE-SERVICE")
public interface EmployeeClient {
    @GetMapping("/api/employees/department/{departmentId}")
    List<Map<String, Object>> getEmployeesByDepartment(@PathVariable("departmentId") Long departmentId);

    @GetMapping("/api/employees/{id}")
    Map<String, Object> getEmployeeById(@PathVariable("id") Long id);
}
