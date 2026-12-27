package com.ems.payroll.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Map;

@FeignClient(name = "LEAVE-SERVICE")
public interface LeaveClient {
    @GetMapping("/api/leaves/employee/{employeeId}/summary")
    Map<String, Object> getMonthlySummary(@PathVariable("employeeId") Long employeeId, @RequestParam("month") int month, @RequestParam("year") int year);
}
