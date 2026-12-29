package com.ems.payroll.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;

@FeignClient(name = "NOTIFICATION-SERVICE")
public interface NotificationClient {
    @PostMapping("/api/notifications")
    Map<String, Object> send(@RequestBody Map<String, Object> payload);

    @PostMapping("/api/activities")
    Map<String, Object> recordActivity(@RequestBody Map<String, Object> payload);
}
