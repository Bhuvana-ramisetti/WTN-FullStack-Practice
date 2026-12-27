package com.ems.attendance.controller;

import com.ems.attendance.client.ActivityClient;
import com.ems.attendance.client.EmployeeClient;
import com.ems.attendance.entity.Attendance;
import com.ems.attendance.entity.WorkScheduleConfig;
import com.ems.attendance.repository.AttendanceRepository;
import com.ems.attendance.repository.WorkScheduleConfigRepository;
import com.ems.attendance.service.AttendanceCalculationService;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/attendance")
@Tag(name = "Attendance", description = "8-Hour Shift Tracking, Break Management, Monitoring & Reports")
public class AttendanceController {

    private final AttendanceRepository repo;
    private final WorkScheduleConfigRepository scheduleRepo;
    private final AttendanceCalculationService calcService;
    private final ActivityClient activityClient;
    private final EmployeeClient employeeClient;

    public AttendanceController(AttendanceRepository repo,
                                WorkScheduleConfigRepository scheduleRepo,
                                AttendanceCalculationService calcService,
                                ActivityClient activityClient,
                                EmployeeClient employeeClient) {
        this.repo = repo;
        this.scheduleRepo = scheduleRepo;
        this.calcService = calcService;
        this.activityClient = activityClient;
        this.employeeClient = employeeClient;
    }

    private WorkScheduleConfig getSchedule() {
        return scheduleRepo.findAll().stream().findFirst().orElseGet(() -> {
            WorkScheduleConfig cfg = new WorkScheduleConfig();
            return scheduleRepo.save(cfg);
        });
    }

    @GetMapping("/schedule")
    public ResponseEntity<WorkScheduleConfig> getWorkSchedule() {
        return ResponseEntity.ok(getSchedule());
    }

    @PutMapping("/schedule")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WorkScheduleConfig> updateWorkSchedule(@RequestBody Map<String, Object> body, Authentication auth) {
        WorkScheduleConfig cfg = getSchedule();
        if (body.get("requiredDailyMinutes") != null) {
            int mins = Integer.parseInt(String.valueOf(body.get("requiredDailyMinutes")));
            if (mins < 60 || mins > 960) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Required daily minutes must be between 60 and 960");
            }
            cfg.setRequiredDailyMinutes(mins);
        }
        if (body.get("defaultBreakMinutes") != null) {
            int bm = Integer.parseInt(String.valueOf(body.get("defaultBreakMinutes")));
            if (bm < 0 || bm > 240) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Default break minutes must be between 0 and 240");
            }
            cfg.setDefaultBreakMinutes(bm);
        }
        if (body.get("breakTrackingEnabled") != null) {
            cfg.setBreakTrackingEnabled(Boolean.parseBoolean(String.valueOf(body.get("breakTrackingEnabled"))));
        }
        if (body.get("shiftStartTime") != null && !String.valueOf(body.get("shiftStartTime")).isBlank()) {
            cfg.setShiftStartTime(LocalTime.parse(String.valueOf(body.get("shiftStartTime"))));
        }
        if (body.get("shiftEndTime") != null && !String.valueOf(body.get("shiftEndTime")).isBlank()) {
            cfg.setShiftEndTime(LocalTime.parse(String.valueOf(body.get("shiftEndTime"))));
        }
        if (body.get("lateThresholdMinutes") != null) {
            cfg.setLateThresholdMinutes(Integer.parseInt(String.valueOf(body.get("lateThresholdMinutes"))));
        }
        Claims claims = (Claims) auth.getCredentials();
        cfg.setUpdatedBy(claims.get("fullName") != null ? String.valueOf(claims.get("fullName")) : auth.getName());
        return ResponseEntity.ok(scheduleRepo.save(cfg));
    }

    @PostMapping("/check-in")
    public ResponseEntity<Attendance> checkIn(@RequestBody(required = false) Map<String, Object> body, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = resolveEmployeeId(body, claims);
        LocalDate today = LocalDate.now();
        Optional<Attendance> existing = repo.findByEmployeeIdAndAttendanceDate(empId, today);
        if (existing.isPresent() && existing.get().getCheckInTime() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Duplicate check-in blocked: already checked in today at " + existing.get().getCheckInTime());
        }
        WorkScheduleConfig cfg = getSchedule();
        Attendance a = existing.orElseGet(Attendance::new);
        a.setEmployeeId(empId);
        a.setEmployeeName(claims.get("fullName") != null ? String.valueOf(claims.get("fullName")) : auth.getName());
        if (claims.get("departmentId") != null) a.setDepartmentId(Long.valueOf(String.valueOf(claims.get("departmentId"))));
        try {
            Map<String, Object> emp = employeeClient.getEmployeeById(empId);
            if (emp != null) {
                if (emp.get("fullName") != null) a.setEmployeeName(String.valueOf(emp.get("fullName")));
                if (emp.get("employeeCode") != null) a.setEmployeeCode(String.valueOf(emp.get("employeeCode")));
                if (emp.get("departmentId") != null) a.setDepartmentId(Long.valueOf(String.valueOf(emp.get("departmentId"))));
                if (emp.get("managerId") != null) a.setManagerId(Long.valueOf(String.valueOf(emp.get("managerId"))));
            }
        } catch (Exception ignored) {}
        a.setAttendanceDate(today);

        LocalTime now = LocalTime.now().withNano(0);
        if (body != null && body.get("checkInTime") != null && !String.valueOf(body.get("checkInTime")).isBlank()) {
            now = LocalTime.parse(String.valueOf(body.get("checkInTime")));
        }
        a.setCheckInTime(now);
        a.setBreakMinutes(0);
        LocalTime lateCutoff = cfg.getShiftStartTime().plusMinutes(cfg.getLateThresholdMinutes());
        a.setStatus(now.isAfter(lateCutoff) ? "LATE" : "PRESENT");
        if (body != null && body.get("notes") != null) a.setNotes(String.valueOf(body.get("notes")));

        calcService.applyWorkingHourMetrics(a, cfg, now);
        a = repo.save(a);
        logActivity(empId, a.getEmployeeName(), a.getEmployeeCode(), a.getDepartmentId(), a.getManagerId(), claims, "CHECK_IN",
                a.getEmployeeName() + " checked in at " + now, "Status: " + a.getStatus());
        return ResponseEntity.status(HttpStatus.CREATED).body(a);
    }

    @PostMapping("/check-out")
    public ResponseEntity<Attendance> checkOut(@RequestBody(required = false) Map<String, Object> body, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = resolveEmployeeId(body, claims);
        LocalDate today = LocalDate.now();
        Attendance a = repo.findByEmployeeIdAndAttendanceDate(empId, today)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "You have not checked in today yet"));
        if (a.getCheckInTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot check out without a valid check-in time");
        }
        if (a.getCheckOutTime() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already checked out today at " + a.getCheckOutTime());
        }

        WorkScheduleConfig cfg = getSchedule();
        LocalTime outTime = LocalTime.now().withNano(0);
        if (body != null && body.get("checkOutTime") != null && !String.valueOf(body.get("checkOutTime")).isBlank()) {
            outTime = LocalTime.parse(String.valueOf(body.get("checkOutTime")));
        }
        if (!outTime.isAfter(a.getCheckInTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid check-out time: check-out (" + outTime + ") must be after check-in (" + a.getCheckInTime() + ")");
        }

        int breakMins = Boolean.TRUE.equals(cfg.getBreakTrackingEnabled()) ? cfg.getDefaultBreakMinutes() : 0;
        if (body != null && body.get("breakMinutes") != null && !String.valueOf(body.get("breakMinutes")).isBlank()) {
            breakMins = Math.max(0, Integer.parseInt(String.valueOf(body.get("breakMinutes"))));
        }
        long totalSpanMins = Duration.between(a.getCheckInTime(), outTime).toMinutes();
        if (breakMins > totalSpanMins) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Break time cannot exceed total elapsed shift duration");
        }

        a.setCheckOutTime(outTime);
        a.setBreakMinutes(breakMins);
        calcService.applyWorkingHourMetrics(a, cfg, outTime);

        if (a.getWorkingHours() < 4.5) {
            a.setStatus("HALF_DAY");
        } else if (!"LATE".equals(a.getStatus())) {
            a.setStatus("PRESENT");
        }
        if (body != null && body.get("notes") != null) a.setNotes(String.valueOf(body.get("notes")));
        a = repo.save(a);

        logActivity(empId, a.getEmployeeName(), a.getEmployeeCode(), a.getDepartmentId(), a.getManagerId(), claims, "CHECK_OUT",
                a.getEmployeeName() + " checked out at " + outTime + " (" + a.getWorkingHoursFormatted() + " hrs)",
                "Break: " + breakMins + "m · Status: " + a.getWorkStatus() + " · OT: " + a.getOvertimeHoursFormatted());
        return ResponseEntity.ok(a);
    }

    @GetMapping("/today")
    public ResponseEntity<?> getMyToday(Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : 0L;
        Optional<Attendance> opt = repo.findByEmployeeIdAndAttendanceDate(empId, LocalDate.now());
        if (opt.isEmpty()) return ResponseEntity.ok(null);
        Attendance a = opt.get();
        if (a.getCheckInTime() != null && a.getCheckOutTime() == null) {
            calcService.applyWorkingHourMetrics(a, getSchedule(), LocalTime.now().withNano(0));
        }
        return ResponseEntity.ok(a);
    }

    @GetMapping("/my")
    public ResponseEntity<List<Attendance>> getMyHistory(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        Long empId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : 0L;
        YearMonth ym = YearMonth.of(year != null ? year : LocalDate.now().getYear(), month != null ? month : LocalDate.now().getMonthValue());
        return ResponseEntity.ok(repo.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(empId, ym.atDay(1), ym.atEndOfMonth()));
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<Attendance>> getEmployeeAttendance(
            @PathVariable Long employeeId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication auth) {
        enforceEmployeeAccess(employeeId, auth);
        YearMonth ym = YearMonth.of(year != null ? year : LocalDate.now().getYear(), month != null ? month : LocalDate.now().getMonthValue());
        return ResponseEntity.ok(repo.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(employeeId, ym.atDay(1), ym.atEndOfMonth()));
    }

    @GetMapping("/employee/{employeeId}/summary")
    public ResponseEntity<Map<String, Object>> getEmployeeSummary(
            @PathVariable Long employeeId,
            @RequestParam int month,
            @RequestParam int year,
            Authentication auth) {
        enforceEmployeeAccess(employeeId, auth);
        YearMonth ym = YearMonth.of(year, month);
        List<Attendance> records = repo.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(employeeId, ym.atDay(1), ym.atEndOfMonth());
        int totalWorkingDays = countWeekdays(ym);
        long presentDays = records.stream().filter(r -> "PRESENT".equals(r.getStatus()) || "LATE".equals(r.getStatus())).count();
        long lateDays = records.stream().filter(r -> "LATE".equals(r.getStatus())).count();
        long halfDays = records.stream().filter(r -> "HALF_DAY".equals(r.getStatus())).count();
        long absentDays = records.stream().filter(r -> "ABSENT".equals(r.getStatus())).count();
        long leaveDays = records.stream().filter(r -> "ON_LEAVE".equals(r.getStatus())).count();
        double totalHours = Math.round(records.stream().mapToDouble(r -> r.getWorkingHours() == null ? 0 : r.getWorkingHours()).sum() * 100.0) / 100.0;
        int totalOvertimeMinutes = records.stream().mapToInt(r -> r.getOvertimeMinutes() == null ? 0 : r.getOvertimeMinutes()).sum();
        int totalShortfallMinutes = records.stream().mapToInt(r -> r.getShortfallMinutes() == null ? 0 : r.getShortfallMinutes()).sum();
        double totalOvertimeHours = Math.round((totalOvertimeMinutes / 60.0) * 100.0) / 100.0;
        double effectivePresent = presentDays + (halfDays * 0.5);
        double avgHours = (presentDays + halfDays) > 0 ? Math.round((totalHours / (presentDays + halfDays)) * 100.0) / 100.0 : 0.0;
        double rate = totalWorkingDays > 0 ? Math.min(100.0, Math.round(((effectivePresent + leaveDays) / totalWorkingDays) * 1000.0) / 10.0) : 0.0;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("employeeId", employeeId);
        summary.put("month", month);
        summary.put("year", year);
        summary.put("totalWorkingDays", totalWorkingDays);
        summary.put("recordedDays", records.size());
        summary.put("presentDays", presentDays);
        summary.put("lateDays", lateDays);
        summary.put("halfDays", halfDays);
        summary.put("absentDays", absentDays);
        summary.put("onLeaveDays", leaveDays);
        summary.put("effectivePresentDays", effectivePresent);
        summary.put("totalHours", totalHours);
        summary.put("totalOvertimeMinutes", totalOvertimeMinutes);
        summary.put("totalOvertimeHours", totalOvertimeHours);
        summary.put("totalOvertimeFormatted", AttendanceCalculationService.formatMinutes(totalOvertimeMinutes));
        summary.put("totalShortfallFormatted", AttendanceCalculationService.formatMinutes(totalShortfallMinutes));
        summary.put("averageHoursPerDay", avgHours);
        summary.put("attendanceRate", rate);
        return ResponseEntity.ok(summary);
    }

    /**
     * Real-time Employee Monitoring view for Managers & Admins.
     */
    @GetMapping("/monitoring")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<Map<String, Object>> getLiveMonitoring(Authentication auth) {
        LocalDate today = LocalDate.now();
        WorkScheduleConfig cfg = getSchedule();
        List<Map<String, Object>> assigned = new ArrayList<>();
        try {
            assigned = employeeClient.getAssignedEmployees();
        } catch (Exception ignored) {}

        List<Attendance> todayList = repo.findByAttendanceDate(today);
        Map<Long, Attendance> byEmp = new HashMap<>();
        for (Attendance a : todayList) {
            if (a.getCheckInTime() != null && a.getCheckOutTime() == null) {
                calcService.applyWorkingHourMetrics(a, cfg, LocalTime.now().withNano(0));
            }
            byEmp.put(a.getEmployeeId(), a);
        }

        int workingNow = 0, presentToday = 0, absentToday = 0, onLeaveToday = 0, completedToday = 0;
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> emp : assigned) {
            Long empId = Long.valueOf(String.valueOf(emp.get("id")));
            Attendance att = byEmp.get(empId);
            String state = "NOT_CHECKED_IN";
            if (att != null) {
                if ("ON_LEAVE".equals(att.getStatus())) { state = "ON_LEAVE"; onLeaveToday++; }
                else if ("ABSENT".equals(att.getStatus())) { state = "ABSENT"; absentToday++; }
                else if (att.getCheckInTime() != null && att.getCheckOutTime() == null) {
                    state = "WORKING";
                    workingNow++;
                    presentToday++;
                } else if (att.getCheckOutTime() != null) {
                    state = att.getWorkStatus() != null ? att.getWorkStatus() : "COMPLETED";
                    presentToday++;
                    if ("COMPLETED".equals(state) || "OVERTIME".equals(state)) completedToday++;
                }
            } else {
                absentToday++;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("employeeId", empId);
            row.put("employeeCode", emp.get("employeeCode"));
            row.put("employeeName", emp.get("fullName"));
            row.put("email", emp.get("email"));
            row.put("designation", emp.get("designation"));
            row.put("departmentName", emp.get("departmentName"));
            row.put("role", emp.get("role"));
            row.put("liveStatus", state);
            row.put("checkInTime", att != null ? att.getCheckInTime() : null);
            row.put("checkOutTime", att != null ? att.getCheckOutTime() : null);
            row.put("breakMinutes", att != null ? att.getBreakMinutes() : 0);
            row.put("workingHoursFormatted", att != null ? att.getWorkingHoursFormatted() : "00:00");
            row.put("remainingHoursFormatted", att != null ? att.getRemainingHoursFormatted() : AttendanceCalculationService.formatMinutes(cfg.getRequiredDailyMinutes()));
            row.put("overtimeHoursFormatted", att != null ? att.getOvertimeHoursFormatted() : "00:00");
            row.put("shortfallHoursFormatted", att != null ? att.getShortfallHoursFormatted() : "00:00");
            row.put("workStatus", att != null ? att.getWorkStatus() : "PENDING");
            rows.add(row);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("date", today.toString());
        res.put("schedule", cfg);
        res.put("totalAssigned", assigned.size());
        res.put("workingNow", workingNow);
        res.put("presentToday", presentToday);
        res.put("absentToday", absentToday);
        res.put("onLeaveToday", onLeaveToday);
        res.put("completedToday", completedToday);
        res.put("employees", rows);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/report")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<List<Attendance>> getReport(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long employeeId,
            Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role"));
        YearMonth ym = YearMonth.of(year != null ? year : LocalDate.now().getYear(), month != null ? month : LocalDate.now().getMonthValue());
        Long effectiveDept = departmentId;
        if ("MANAGER".equals(role)) {
            Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
            Long liveDept = resolveLiveDepartmentId(myEmpId, claims);
            if (liveDept != null) effectiveDept = liveDept;
        }
        List<Attendance> list;
        if (employeeId != null) {
            list = repo.findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(employeeId, ym.atDay(1), ym.atEndOfMonth());
            if ("MANAGER".equals(role) && effectiveDept != null) {
                Long dept = effectiveDept;
                list = list.stream().filter(a -> Objects.equals(dept, a.getDepartmentId())).toList();
            }
        } else if (effectiveDept != null) {
            list = repo.findByDepartmentIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(effectiveDept, ym.atDay(1), ym.atEndOfMonth());
        } else {
            list = repo.findByAttendanceDateBetweenOrderByAttendanceDateDesc(ym.atDay(1), ym.atEndOfMonth());
        }
        return ResponseEntity.ok(list);
    }

    @PostMapping("/manual")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<Attendance> recordManual(@RequestBody Map<String, Object> body) {
        Long empId = Long.valueOf(String.valueOf(body.get("employeeId")));
        LocalDate date = LocalDate.parse(String.valueOf(body.get("attendanceDate")));
        WorkScheduleConfig cfg = getSchedule();
        Attendance a = repo.findByEmployeeIdAndAttendanceDate(empId, date).orElseGet(Attendance::new);
        a.setEmployeeId(empId);
        a.setAttendanceDate(date);
        if (body.get("employeeName") != null) a.setEmployeeName(String.valueOf(body.get("employeeName")));
        if (body.get("employeeCode") != null) a.setEmployeeCode(String.valueOf(body.get("employeeCode")));
        if (body.get("departmentId") != null) a.setDepartmentId(Long.valueOf(String.valueOf(body.get("departmentId"))));
        if (body.get("checkInTime") != null && !String.valueOf(body.get("checkInTime")).isBlank()) {
            a.setCheckInTime(LocalTime.parse(String.valueOf(body.get("checkInTime"))));
        }
        if (body.get("checkOutTime") != null && !String.valueOf(body.get("checkOutTime")).isBlank()) {
            LocalTime out = LocalTime.parse(String.valueOf(body.get("checkOutTime")));
            if (a.getCheckInTime() != null && !out.isAfter(a.getCheckInTime())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check-out time must be after check-in time");
            }
            a.setCheckOutTime(out);
        }
        int breakMins = body.get("breakMinutes") != null && !String.valueOf(body.get("breakMinutes")).isBlank()
                ? Integer.parseInt(String.valueOf(body.get("breakMinutes")))
                : (Boolean.TRUE.equals(cfg.getBreakTrackingEnabled()) ? cfg.getDefaultBreakMinutes() : 0);
        a.setBreakMinutes(Math.max(0, breakMins));
        a.setStatus(String.valueOf(body.getOrDefault("status", "PRESENT")).toUpperCase());
        if (body.get("notes") != null) a.setNotes(String.valueOf(body.get("notes")));
        calcService.applyWorkingHourMetrics(a, cfg, a.getCheckOutTime());
        return ResponseEntity.ok(repo.save(a));
    }

    @PostMapping("/internal/mark-leave")
    public ResponseEntity<Map<String, Object>> markLeaveDays(@RequestBody Map<String, Object> body) {
        Long empId = Long.valueOf(String.valueOf(body.get("employeeId")));
        String empName = String.valueOf(body.getOrDefault("employeeName", ""));
        String empCode = String.valueOf(body.getOrDefault("employeeCode", ""));
        Long deptId = body.get("departmentId") != null ? Long.valueOf(String.valueOf(body.get("departmentId"))) : null;
        LocalDate start = LocalDate.parse(String.valueOf(body.get("startDate")));
        LocalDate end = LocalDate.parse(String.valueOf(body.get("endDate")));
        String leaveType = String.valueOf(body.getOrDefault("leaveType", "PAID"));
        WorkScheduleConfig cfg = getSchedule();
        int marked = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            Attendance a = repo.findByEmployeeIdAndAttendanceDate(empId, d).orElseGet(Attendance::new);
            a.setEmployeeId(empId);
            a.setEmployeeName(empName);
            a.setEmployeeCode(empCode);
            a.setDepartmentId(deptId);
            a.setAttendanceDate(d);
            a.setCheckInTime(null);
            a.setCheckOutTime(null);
            a.setStatus("ON_LEAVE");
            a.setNotes("Approved " + leaveType + " leave");
            calcService.applyWorkingHourMetrics(a, cfg, null);
            repo.save(a);
            marked++;
        }
        return ResponseEntity.ok(Map.of("markedDays", marked));
    }

    @GetMapping("/stats/today")
    public ResponseEntity<Map<String, Object>> todayStats() {
        LocalDate today = LocalDate.now();
        List<Attendance> list = repo.findByAttendanceDate(today);
        long present = list.stream().filter(a -> "PRESENT".equals(a.getStatus()) || "LATE".equals(a.getStatus())).count();
        long working = list.stream().filter(a -> a.getCheckInTime() != null && a.getCheckOutTime() == null).count();
        long halfDay = list.stream().filter(a -> "HALF_DAY".equals(a.getStatus())).count();
        long onLeave = list.stream().filter(a -> "ON_LEAVE".equals(a.getStatus())).count();
        long absent = list.stream().filter(a -> "ABSENT".equals(a.getStatus())).count();
        return ResponseEntity.ok(Map.of(
                "date", today.toString(),
                "totalMarked", list.size(),
                "present", present,
                "workingNow", working,
                "halfDay", halfDay,
                "onLeave", onLeave,
                "absent", absent
        ));
    }

    private void logActivity(Long empId, String empName, String empCode, Long deptId, Long managerId, Claims claims, String type, String summary, String details) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("employeeId", empId);
            payload.put("employeeName", empName);
            payload.put("employeeCode", empCode);
            payload.put("departmentId", deptId);
            payload.put("managerId", managerId);
            payload.put("actorRole", claims.get("role"));
            payload.put("actionType", type);
            payload.put("summary", summary);
            payload.put("details", details);
            activityClient.record(payload);
        } catch (Exception ignored) {}
    }

    private Long resolveEmployeeId(Map<String, Object> body, Claims claims) {
        if (body != null && body.get("employeeId") != null) {
            return Long.valueOf(String.valueOf(body.get("employeeId")));
        }
        if (claims.get("employeeId") != null) {
            return Long.valueOf(String.valueOf(claims.get("employeeId")));
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee ID not associated with this account");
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

    private void enforceEmployeeAccess(Long employeeId, Authentication auth) {
        Claims claims = (Claims) auth.getCredentials();
        String role = String.valueOf(claims.get("role")).toUpperCase();
        Long myEmpId = claims.get("employeeId") != null ? Long.valueOf(String.valueOf(claims.get("employeeId"))) : null;
        if ("EMPLOYEE".equals(role) && !Objects.equals(myEmpId, employeeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Employees can only access their own attendance records");
        }
    }

    private int countWeekdays(YearMonth ym) {
        int count = 0;
        for (int day = 1; day <= ym.lengthOfMonth(); day++) {
            DayOfWeek dow = ym.atDay(day).getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) count++;
        }
        return count;
    }
}
