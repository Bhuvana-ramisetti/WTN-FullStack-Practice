package com.ems.payroll.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.Map;

@FeignClient(name = "EMPLOYEE-SERVICE")
public interface EmployeeClient {
    @GetMapping("/api/employees/{id}")
    Map<String, Object> getEmployee(@PathVariable("id") Long id);

    @GetMapping("/api/employees/active")
    List<Map<String, Object>> getActiveEmployees();
}
