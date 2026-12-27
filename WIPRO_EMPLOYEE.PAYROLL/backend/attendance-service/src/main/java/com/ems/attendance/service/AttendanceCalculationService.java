package com.ems.attendance.service;

import com.ems.attendance.entity.Attendance;
import com.ems.attendance.entity.WorkScheduleConfig;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalTime;

@Service
public class AttendanceCalculationService {

    public static String formatMinutes(int totalMinutes) {
        int safe = Math.max(0, totalMinutes);
        return String.format("%02d:%02d", safe / 60, safe % 60);
    }

    /**
     * Computes actual working duration (excluding break time when enabled),
     * remaining hours, shortfall, overtime, and status based on the configured daily schedule.
     */
    public void applyWorkingHourMetrics(Attendance a, WorkScheduleConfig cfg, LocalTime referenceEnd) {
        int required = (cfg != null && cfg.getRequiredDailyMinutes() != null && cfg.getRequiredDailyMinutes() > 0)
                ? cfg.getRequiredDailyMinutes()
                : 480;
        boolean breakEnabled = cfg == null || Boolean.TRUE.equals(cfg.getBreakTrackingEnabled());
        int breakMins = (breakEnabled && a.getBreakMinutes() != null) ? Math.max(0, a.getBreakMinutes()) : 0;

        a.setRequiredMinutes(required);
        a.setBreakMinutes(breakMins);

        if (a.getCheckInTime() == null) {
            a.setActualWorkingMinutes(0);
            a.setWorkingHours(0.0);
            a.setRemainingMinutes("ON_LEAVE".equals(a.getStatus()) ? 0 : required);
            a.setShortfallMinutes("ABSENT".equals(a.getStatus()) ? required : 0);
            a.setOvertimeMinutes(0);
            a.setWorkingHoursFormatted("00:00");
            a.setRemainingHoursFormatted(formatMinutes(a.getRemainingMinutes()));
            a.setShortfallHoursFormatted(formatMinutes(a.getShortfallMinutes()));
            a.setOvertimeHoursFormatted("00:00");
            a.setWorkStatus("ON_LEAVE".equals(a.getStatus()) ? "ON_LEAVE" : "ABSENT");
            return;
        }

        LocalTime end = a.getCheckOutTime() != null ? a.getCheckOutTime() : referenceEnd;
        long spanMinutes = end != null ? Duration.between(a.getCheckInTime(), end).toMinutes() : 0;
        int actual = (int) Math.max(0, spanMinutes - breakMins);
        int remaining = Math.max(0, required - actual);
        int overtime = Math.max(0, actual - required);
        int shortfall = a.getCheckOutTime() != null ? Math.max(0, required - actual) : 0;

        a.setActualWorkingMinutes(actual);
        a.setWorkingHours(Math.round((actual / 60.0) * 100.0) / 100.0);
        a.setRemainingMinutes(remaining);
        a.setShortfallMinutes(shortfall);
        a.setOvertimeMinutes(overtime);

        a.setWorkingHoursFormatted(formatMinutes(actual));
        a.setRemainingHoursFormatted(formatMinutes(remaining));
        a.setShortfallHoursFormatted(formatMinutes(shortfall));
        a.setOvertimeHoursFormatted(formatMinutes(overtime));

        if (a.getCheckOutTime() == null) {
            a.setWorkStatus(actual >= required ? "OVERTIME" : "IN_PROGRESS");
        } else if (overtime > 0) {
            a.setWorkStatus("OVERTIME");
        } else if (actual >= required) {
            a.setWorkStatus("COMPLETED");
        } else {
            a.setWorkStatus("SHORTFALL");
        }
    }
}
