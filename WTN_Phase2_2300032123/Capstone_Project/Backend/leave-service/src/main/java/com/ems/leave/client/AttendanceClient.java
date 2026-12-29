package com.ems.leave.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;

@FeignClient(name = "ATTENDANCE-SERVICE")
public interface AttendanceClient {
    @PostMapping("/api/attendance/internal/mark-leave")
    Map<String, Object> markLeaveDays(@RequestBody Map<String, Object> payload);
}
