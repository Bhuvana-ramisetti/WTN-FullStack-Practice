package com.wtn.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/student")
    public Mono<ResponseEntity<Map<String, Object>>> studentFallback() {
        return buildFallbackResponse("student-service");
    }

    @RequestMapping("/course")
    public Mono<ResponseEntity<Map<String, Object>>> courseFallback() {
        return buildFallbackResponse("course-service");
    }

    @RequestMapping("/marks")
    public Mono<ResponseEntity<Map<String, Object>>> marksFallback() {
        return buildFallbackResponse("marks-service");
    }

    private Mono<ResponseEntity<Map<String, Object>>> buildFallbackResponse(String serviceName) {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "timestamp", LocalDateTime.now().toString(),
                        "status", 503,
                        "service", serviceName,
                        "message", serviceName + " is temporarily unavailable. Circuit Breaker fallback active."
                )));
    }
}
