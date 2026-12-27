package com.ems.leave.controller;

import com.ems.leave.client.AttendanceClient;
import com.ems.leave.client.EmployeeClient;
import com.ems.leave.client.NotificationClient;
import com.ems.leave.entity.LeaveBalance;
import com.ems.leave.entity.LeaveRequest;
import com.ems.leave.repository.LeaveBalanceRepository;
import com.ems.leave.repository.LeaveRequestRepository;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@RestController
@RequestMapping("/api/leaves")
@Tag(name = "Leaves", description = "Leave Applications, Approvals & Balance Management")
public class LeaveController {

    private static final Logger log = LoggerFactory.getLogger(LeaveController.class);
    private final LeaveRequestRepository requestRepo;
    private final LeaveBalanceRepository balanceRepo;
    private final NotificationClient notificationClient;
    private final AttendanceClient attendanceClient;
    private final EmployeeClient employeeClient;

    public LeaveController(LeaveRequestRepository requestRepo,
                           LeaveBalanceRepository balanceRepo,
                           NotificationClient notificationClient,
                           AttendanceClient attendanceClient,
                           EmployeeClient employeeClient) {
        this.requestRepo = requestRepo;
        this.balanceRepo = balanceRepo;
        this.notificationClient = notificationClient;
        this.attendanceClient = attendanceClient;
        this.employeeClient = employeeClient;
    }

    public static class ApplyRequest {
        public Long employeeId;
        @NotBlank(message = "Leave type is required") public String leaveType;
        @NotNull(message = "Start date is required") public LocalDate startDate;
        @NotNull(message = "End date is required") public LocalDate endDate;
        @NotBlank(message = "Reason is required") public String reason;
    }

    public static class ReviewRequest {
        public String comment;
    }

    @PostMapping
    public ResponseEntity<LeaveRequest> apply(@Valid @RequestBody ApplyRequest req, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : req.employeeId;
        if (empId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee ID is required");
        }
        if (req.endDate.isBefore(req.startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date cannot be before start date");
        }

        int workingDays = countWeekdays(req.startDate, req.endDate);
        if (workingDays <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected date range contains no working days (Mon–Fri)");
        }

        String type = req.leaveType.trim().toUpperCase();
        LeaveBalance bal = getOrCreateBalance(empId, req.startDate.getYear());
        validateBalance(bal, type, workingDays);

        LeaveRequest lr = new LeaveRequest();
        lr.setEmployeeId(empId);
        lr.setEmployeeName(claims.get("fullName") != null ? String.valueOf(claims.get("fullName")) : auth.getName());
        if (claims.get("departmentId") != null) lr.setDepartmentId(Long.valueOf(String.valueOf(claims.get("departmentId"))));

        // Fetch live employee metadata so manager/department assignments made after login are ALWAYS accurate
        try {
            Map<String, Object> emp = employeeClient.getEmployeeById(empId);
            if (emp != null) {
                if (emp.get("fullName") != null) lr.setEmployeeName(String.valueOf(emp.get("fullName")));
                if (emp.get("employeeCode") != null) lr.setEmployeeCode(String.valueOf(emp.get("employeeCode")));
                if (emp.get("departmentId") != null) lr.setDepartmentId(Long.valueOf(String.valueOf(emp.get("departmentId"))));
                if (emp.get("managerId") != null) lr.setManagerId(Long.valueOf(String.valueOf(emp.get("managerId"))));
                if (emp.get("managerName") != null) lr.setManagerName(String.valueOf(emp.get("managerName")));
            }
        } catch (Exception e) {
            log.warn("Could not refresh employee metadata for leave {}: {}", empId, e.getMessage());
        }

        lr.setLeaveType(type);
        lr.setStartDate(req.startDate);
        lr.setEndDate(req.endDate);
        lr.setTotalDays(workingDays);
        lr.setReason(req.reason.trim());
        lr.setStatus("PENDING");
        lr = requestRepo.save(lr);

        // Notify the specific assigned Manager (or ADMIN if no manager is assigned) + ActivityLog
        try {
            Map<String, Object> notif = new HashMap<>();
            if (lr.getManagerId() != null) {
                notif.put("recipientEmployeeId", lr.getManagerId());
            } else {
                notif.put("recipientRole", "ADMIN");
            }
            notif.put("type", "LEAVE_APPLIED");
            notif.put("title", "New Leave Application");
            notif.put("message", lr.getEmployeeName() + " (" + (lr.getEmployeeCode() != null ? lr.getEmployeeCode() : "#" + lr.getEmployeeId()) + ") applied for " + workingDays + " day(s) of " + type + " leave (" + req.startDate + " to " + req.endDate + ").");
            notif.put("referenceId", lr.getId());
            notif.put("referenceType", "LEAVE");
            notificationClient.send(notif);

            Map<String, Object> act = new HashMap<>();
            act.put("employeeId", lr.getEmployeeId());
            act.put("employeeName", lr.getEmployeeName());
            act.put("employeeCode", lr.getEmployeeCode());
            act.put("departmentId", lr.getDepartmentId());
            act.put("managerId", lr.getManagerId());
            act.put("actorRole", String.valueOf(claims.get("role")));
            act.put("actionType", "LEAVE_APPLIED");
            act.put("summary", lr.getEmployeeName() + " applied for " + workingDays + "d " + type + " leave");
            act.put("details", req.startDate + " to " + req.endDate + " · " + lr.getReason());
            notificationClient.recordActivity(act);
        } catch (Exception e) {
            log.warn("Notification skipped for leave {}: {}", lr.getId(), e.getMessage());
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(lr);
    }

    @GetMapping("/my")
    public ResponseEntity<List<LeaveRequest>> getMy(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : 0L;
        return ResponseEntity.ok(requestRepo.findByEmployeeIdOrderByCreatedAtDesc(empId));
    }

    @GetMapping("/balances/my")
    public ResponseEntity<LeaveBalance> getMyBalance(@RequestParam(required = false) Integer year, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : 0L;
        return ResponseEntity.ok(getOrCreateBalance(empId, year != null ? year : LocalDate.now().getYear()));
    }

    @GetMapping("/balances/{employeeId}")
    public ResponseEntity<LeaveBalance> getBalance(@PathVariable Long employeeId, @RequestParam(required = false) Integer year, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, employeeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employees can only view their own leave balance");
        }
        return ResponseEntity.ok(getOrCreateBalance(employeeId, year != null ? year : LocalDate.now().getYear()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<LeaveRequest>> getAll(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long departmentId,
            Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("MANAGER".equals(role)) {
            Long mgrEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
            Long mgrDeptId = resolveLiveDepartmentId(mgrEmpId, claims);
            List<LeaveRequest> list = requestRepo.findAllByOrderByCreatedAtDesc().stream()
                    .filter(lr -> (mgrEmpId != null && Objects.equals(lr.getManagerId(), mgrEmpId))
                            || (lr.getManagerId() == null && mgrDeptId != null && Objects.equals(lr.getDepartmentId(), mgrDeptId)))
                    .toList();
            if (status != null && !status.isBlank()) {
                String st = status.toUpperCase();
                list = list.stream().filter(lr -> st.equalsIgnoreCase(lr.getStatus())).toList();
            }
            return ResponseEntity.ok(list);
        }

        if (departmentId != null && status != null && !status.isBlank()) {
            return ResponseEntity.ok(requestRepo.findByDepartmentIdAndStatusOrderByCreatedAtDesc(departmentId, status.toUpperCase()));
        } else if (departmentId != null) {
            return ResponseEntity.ok(requestRepo.findByDepartmentIdOrderByCreatedAtDesc(departmentId));
        } else if (status != null && !status.isBlank()) {
            return ResponseEntity.ok(requestRepo.findByStatusOrderByCreatedAtDesc(status.toUpperCase()));
        }
        return ResponseEntity.ok(requestRepo.findAllByOrderByCreatedAtDesc());
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<LeaveRequest> approve(@PathVariable Long id, @RequestBody(required = false) ReviewRequest req, Authentication auth) {
        LeaveRequest lr = requestRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found"));
        if (!"PENDING".equals(lr.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING leave requests can be approved");
        }
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("MANAGER".equals(role)) {
            Long mgrEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
            Long mgrDept = resolveLiveDepartmentId(mgrEmpId, claims);
            boolean assignedToMgr = lr.getManagerId() != null && Objects.equals(lr.getManagerId(), mgrEmpId);
            boolean unassignedSameDept = lr.getManagerId() == null && mgrDept != null && Objects.equals(mgrDept, lr.getDepartmentId());
            if (!assignedToMgr && !unassignedSameDept) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned manager or Admin can approve this leave request");
            }
        }

        lr.setStatus("APPROVED");
        lr.setReviewedBy(claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null);
        lr.setReviewerName(String.valueOf(claims.get("fullName")));
        lr.setReviewComment(req != null && req.comment != null ? req.comment : "Approved");
        lr.setReviewedAt(LocalDateTime.now());
        lr = requestRepo.save(lr);

        // Update leave balance
        LeaveBalance bal = getOrCreateBalance(lr.getEmployeeId(), lr.getStartDate().getYear());
        applyLeaveDeduction(bal, lr.getLeaveType(), lr.getTotalDays());
        balanceRepo.save(bal);

        // Sync approved leave dates to AttendanceService
        try {
            Map<String, Object> attPayload = new HashMap<>();
            attPayload.put("employeeId", lr.getEmployeeId());
            attPayload.put("employeeName", lr.getEmployeeName());
            attPayload.put("employeeCode", lr.getEmployeeCode() != null ? lr.getEmployeeCode() : "");
            attPayload.put("departmentId", lr.getDepartmentId());
            attPayload.put("startDate", lr.getStartDate().toString());
            attPayload.put("endDate", lr.getEndDate().toString());
            attPayload.put("leaveType", lr.getLeaveType());
            attendanceClient.markLeaveDays(attPayload);
        } catch (Exception e) {
            log.warn("Attendance sync skipped for approved leave {}: {}", lr.getId(), e.getMessage());
        }

        // Notify employee & record activity
        sendDecisionNotification(lr, "LEAVE_APPROVED", "Leave Request Approved",
                "Your " + lr.getLeaveType() + " leave (" + lr.getStartDate() + " to " + lr.getEndDate() + ") was approved by " + lr.getReviewerName() + ".");
        try {
            Map<String, Object> act = new HashMap<>();
            act.put("employeeId", lr.getEmployeeId());
            act.put("employeeName", lr.getEmployeeName());
            act.put("departmentId", lr.getDepartmentId());
            act.put("actorRole", role);
            act.put("actionType", "LEAVE_APPROVED");
            act.put("summary", lr.getEmployeeName() + "'s " + lr.getLeaveType() + " leave approved");
            act.put("details", "By " + lr.getReviewerName() + " · " + lr.getReviewComment());
            notificationClient.recordActivity(act);
        } catch (Exception ignored) {}

        return ResponseEntity.ok(lr);
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<LeaveRequest> reject(@PathVariable Long id, @RequestBody(required = false) ReviewRequest req, Authentication auth) {
        LeaveRequest lr = requestRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found"));
        if (!"PENDING".equals(lr.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING leave requests can be rejected");
        }
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        if ("MANAGER".equals(role)) {
            Long mgrEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
            Long mgrDept = resolveLiveDepartmentId(mgrEmpId, claims);
            boolean assignedToMgr = lr.getManagerId() != null && Objects.equals(lr.getManagerId(), mgrEmpId);
            boolean unassignedSameDept = lr.getManagerId() == null && mgrDept != null && Objects.equals(mgrDept, lr.getDepartmentId());
            if (!assignedToMgr && !unassignedSameDept) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned manager or Admin can reject this leave request");
            }
        }
        lr.setStatus("REJECTED");
        lr.setReviewedBy(claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null);
        lr.setReviewerName(String.valueOf(claims.get("fullName")));
        lr.setReviewComment(req != null && req.comment != null ? req.comment : "Rejected");
        lr.setReviewedAt(LocalDateTime.now());
        lr = requestRepo.save(lr);

        sendDecisionNotification(lr, "LEAVE_REJECTED", "Leave Request Rejected",
                "Your " + lr.getLeaveType() + " leave (" + lr.getStartDate() + " to " + lr.getEndDate() + ") was rejected by " + lr.getReviewerName() + ". Reason: " + lr.getReviewComment());
        try {
            Map<String, Object> act = new HashMap<>();
            act.put("employeeId", lr.getEmployeeId());
            act.put("employeeName", lr.getEmployeeName());
            act.put("departmentId", lr.getDepartmentId());
            act.put("actorRole", role);
            act.put("actionType", "LEAVE_REJECTED");
            act.put("summary", lr.getEmployeeName() + "'s " + lr.getLeaveType() + " leave rejected");
            act.put("details", "By " + lr.getReviewerName() + " · " + lr.getReviewComment());
            notificationClient.recordActivity(act);
        } catch (Exception ignored) {}
        return ResponseEntity.ok(lr);
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<LeaveRequest> cancel(@PathVariable Long id, Authentication auth) {
        LeaveRequest lr = requestRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found"));
        Claims claims = (Claims) auth.getCredentials();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if (!Objects.equals(lr.getEmployeeId(), myEmpId) && !"ADMIN".equals(String.valueOf(claims.get("role")))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own leave requests");
        }
        if (!"PENDING".equals(lr.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PENDING leave requests can be cancelled");
        }
        lr.setStatus("CANCELLED");
        lr = requestRepo.save(lr);
        try {
            Map<String, Object> act = new HashMap<>();
            act.put("employeeId", lr.getEmployeeId());
            act.put("employeeName", lr.getEmployeeName());
            act.put("departmentId", lr.getDepartmentId());
            act.put("actorRole", String.valueOf(claims.get("role")));
            act.put("actionType", "LEAVE_CANCELLED");
            act.put("summary", lr.getEmployeeName() + " cancelled " + lr.getLeaveType() + " leave");
            act.put("details", lr.getStartDate() + " to " + lr.getEndDate());
            notificationClient.recordActivity(act);
        } catch (Exception ignored) {}
        return ResponseEntity.ok(lr);
    }

    @GetMapping("/employee/{employeeId}/summary")
    public ResponseEntity<Map<String, Object>> getMonthlySummary(
            @PathVariable Long employeeId,
            @RequestParam int month,
            @RequestParam int year,
            Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, employeeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employees can only access their own leave summary");
        }
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        List<LeaveRequest> approved = requestRepo.findByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                employeeId, "APPROVED", end, start);
        int paidDays = 0;
        int unpaidDays = 0;
        for (LeaveRequest lr : approved) {
            LocalDate s = lr.getStartDate().isBefore(start) ? start : lr.getStartDate();
            LocalDate e = lr.getEndDate().isAfter(end) ? end : lr.getEndDate();
            int days = countWeekdays(s, e);
            if ("UNPAID".equalsIgnoreCase(lr.getLeaveType())) unpaidDays += days;
            else paidDays += days;
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("employeeId", employeeId);
        summary.put("month", month);
        summary.put("year", year);
        summary.put("paidLeaveDays", paidDays);
        summary.put("unpaidLeaveDays", unpaidDays);
        summary.put("totalApprovedLeaveDays", paidDays + unpaidDays);
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/stats/dashboard")
    public ResponseEntity<Map<String, Object>> stats() {
        List<LeaveRequest> all = requestRepo.findAll();
        long pending = all.stream().filter(l -> "PENDING".equals(l.getStatus())).count();
        long approved = all.stream().filter(l -> "APPROVED".equals(l.getStatus())).count();
        long rejected = all.stream().filter(l -> "REJECTED".equals(l.getStatus())).count();
        return ResponseEntity.ok(Map.of(
                "total", all.size(),
                "pending", pending,
                "approved", approved,
                "rejected", rejected,
                "recentLeaves", requestRepo.findTop5ByOrderByCreatedAtDesc()
        ));
    }

    private void sendDecisionNotification(LeaveRequest lr, String type, String title, String message) {
        try {
            Map<String, Object> notif = new HashMap<>();
            notif.put("recipientEmployeeId", lr.getEmployeeId());
            notif.put("type", type);
            notif.put("title", title);
            notif.put("message", message);
            notif.put("referenceId", lr.getId());
            notif.put("referenceType", "LEAVE");
            notificationClient.send(notif);
        } catch (Exception e) {
            log.warn("Notification skipped: {}", e.getMessage());
        }
    }

    private LeaveBalance getOrCreateBalance(Long employeeId, int year) {
        return balanceRepo.findByEmployeeIdAndLeaveYear(employeeId, year).orElseGet(() -> {
            LeaveBalance b = new LeaveBalance();
            b.setEmployeeId(employeeId);
            b.setLeaveYear(year);
            return balanceRepo.save(b);
        });
    }

    private void validateBalance(LeaveBalance bal, String type, int days) {
        switch (type) {
            case "PAID" -> { if (bal.getPaidUsed() + days > bal.getPaidTotal()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient PAID leave balance (" + (bal.getPaidTotal() - bal.getPaidUsed()) + " remaining)"); }
            case "SICK" -> { if (bal.getSickUsed() + days > bal.getSickTotal()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient SICK leave balance (" + (bal.getSickTotal() - bal.getSickUsed()) + " remaining)"); }
            case "CASUAL" -> { if (bal.getCasualUsed() + days > bal.getCasualTotal()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient CASUAL leave balance (" + (bal.getCasualTotal() - bal.getCasualUsed()) + " remaining)"); }
            default -> {}
        }
    }

    private void applyLeaveDeduction(LeaveBalance bal, String type, int days) {
        switch (type) {
            case "PAID" -> bal.setPaidUsed(bal.getPaidUsed() + days);
            case "SICK" -> bal.setSickUsed(bal.getSickUsed() + days);
            case "CASUAL" -> bal.setCasualUsed(bal.getCasualUsed() + days);
            case "UNPAID" -> bal.setUnpaidUsed(bal.getUnpaidUsed() + days);
            default -> {}
        }
    }

    private Long resolveLiveDepartmentId(Long empId, Claims claims) {
        if (empId != null) {
            try {
                Map<String, Object> emp = employeeClient.getEmployeeById(empId);
                if (emp != null && emp.get("departmentId") != null) {
                    return Long.valueOf(String.valueOf(emp.get("departmentId")));
                }
            } catch (Exception ignored) {}
        }
        return claims.get("departmentId") != null ? Long.valueOf(String.valueOf(claims.get("departmentId"))) : null;
    }

    private int countWeekdays(LocalDate start, LocalDate end) {
        int count = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) count++;
        }
        return count;
    }
}
