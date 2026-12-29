package com.ems.notification.controller;

import com.ems.notification.entity.Notification;
import com.ems.notification.repository.NotificationRepository;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Leave, Payroll, Payslip & System Notifications")
public class NotificationController {

    private final NotificationRepository repo;

    public NotificationController(NotificationRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/my")
    public ResponseEntity<List<Notification>> getMy(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role"));
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;

        List<Notification> result = new ArrayList<>();
        if (empId != null) result.addAll(repo.findByRecipientEmployeeIdOrderByCreatedAtDesc(empId));
        if ("ADMIN".equals(role) || "MANAGER".equals(role)) {
            repo.findByRecipientRoleOrderByCreatedAtDesc(role).stream()
                    .filter(n -> result.stream().noneMatch(e -> Objects.equals(e.getId(), n.getId())))
                    .forEach(result::add);
        }
        repo.findByRecipientRoleOrderByCreatedAtDesc("ALL").stream()
                .filter(n -> result.stream().noneMatch(e -> Objects.equals(e.getId(), n.getId())))
                .forEach(result::add);
        result.sort(Comparator.comparing(Notification::getCreatedAt).reversed());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        String role = String.valueOf(claims.get("role"));
        Set<Long> unreadIds = new HashSet<>();
        if (empId != null) repo.findByRecipientEmployeeIdAndReadFalse(empId).forEach(n -> unreadIds.add(n.getId()));
        repo.findByRecipientRoleOrderByCreatedAtDesc("ALL").stream().filter(n -> !n.isRead()).forEach(n -> unreadIds.add(n.getId()));
        if ("ADMIN".equals(role) || "MANAGER".equals(role)) {
            repo.findByRecipientRoleOrderByCreatedAtDesc(role).stream().filter(n -> !n.isRead()).forEach(n -> unreadIds.add(n.getId()));
        }
        return ResponseEntity.ok(Map.of("count", (long) unreadIds.size()));
    }

    @PostMapping
    public ResponseEntity<Notification> create(@RequestBody Map<String, Object> body) {
        Notification n = new Notification();
        if (body.get("recipientEmployeeId") != null) {
            n.setRecipientEmployeeId(Long.valueOf(String.valueOf(body.get("recipientEmployeeId"))));
        }
        n.setRecipientEmail(body.get("recipientEmail") != null ? String.valueOf(body.get("recipientEmail")) : null);
        n.setRecipientRole(body.get("recipientRole") != null ? String.valueOf(body.get("recipientRole")) : null);
        n.setType(String.valueOf(body.getOrDefault("type", "SYSTEM")));
        n.setTitle(String.valueOf(body.getOrDefault("title", "Notification")));
        n.setMessage(String.valueOf(body.getOrDefault("message", "")));
        if (body.get("referenceId") != null) n.setReferenceId(Long.valueOf(String.valueOf(body.get("referenceId"))));
        if (body.get("referenceType") != null) n.setReferenceType(String.valueOf(body.get("referenceType")));
        n.setRead(false);
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(n));
    }

    @PostMapping("/broadcast")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Notification> broadcast(@RequestBody Map<String, Object> body) {
        Notification n = new Notification();
        n.setRecipientRole("ALL");
        n.setType("ANNOUNCEMENT");
        n.setTitle(String.valueOf(body.getOrDefault("title", "Company Announcement")));
        n.setMessage(String.valueOf(body.getOrDefault("message", "")));
        n.setRead(false);
        return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(n));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Notification> markRead(@PathVariable Long id) {
        Notification n = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        n.setRead(true);
        return ResponseEntity.ok(repo.save(n));
    }

    @PutMapping("/mark-all-read")
    public ResponseEntity<Map<String, String>> markAllRead(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if (empId != null) {
            List<Notification> unread = repo.findByRecipientEmployeeIdAndReadFalse(empId);
            unread.forEach(n -> n.setRead(true));
            repo.saveAll(unread);
        }
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        repo.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Notification deleted"));
    }
}
