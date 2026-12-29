package com.ems.attendance.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;

@FeignClient(name = "NOTIFICATION-SERVICE")
public interface ActivityClient {
    @PostMapping("/api/activities")
    Map<String, Object> record(@RequestBody Map<String, Object> payload);
}
