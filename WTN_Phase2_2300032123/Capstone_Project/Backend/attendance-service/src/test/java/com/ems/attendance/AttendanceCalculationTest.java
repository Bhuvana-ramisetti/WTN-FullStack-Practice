package com.ems.attendance;

import com.ems.attendance.entity.Attendance;
import com.ems.attendance.entity.WorkScheduleConfig;
import com.ems.attendance.service.AttendanceCalculationService;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceCalculationTest {

    private final AttendanceCalculationService svc = new AttendanceCalculationService();

    @Test
    void exactEightHoursWithOneHourBreakMarksCompleted() {
        WorkScheduleConfig cfg = new WorkScheduleConfig();
        cfg.setRequiredDailyMinutes(480);
        cfg.setDefaultBreakMinutes(60);
        cfg.setBreakTrackingEnabled(true);

        Attendance a = new Attendance();
        a.setCheckInTime(LocalTime.of(9, 0));
        a.setCheckOutTime(LocalTime.of(18, 0));
        a.setBreakMinutes(60);
        a.setStatus("PRESENT");

        svc.applyWorkingHourMetrics(a, cfg, LocalTime.of(18, 0));

        assertEquals(480, a.getActualWorkingMinutes());
        assertEquals(8.0, a.getWorkingHours());
        assertEquals("08:00", a.getWorkingHoursFormatted());
        assertEquals("00:00", a.getRemainingHoursFormatted());
        assertEquals("00:00", a.getShortfallHoursFormatted());
        assertEquals("00:00", a.getOvertimeHoursFormatted());
        assertEquals("COMPLETED", a.getWorkStatus());
    }

    @Test
    void lessThanEightHoursRecordsShortfall() {
        WorkScheduleConfig cfg = new WorkScheduleConfig();
        cfg.setRequiredDailyMinutes(480);
        cfg.setBreakTrackingEnabled(true);

        Attendance a = new Attendance();
        a.setCheckInTime(LocalTime.of(9, 0));
        a.setCheckOutTime(LocalTime.of(16, 30));
        a.setBreakMinutes(60);
        a.setStatus("PRESENT");

        svc.applyWorkingHourMetrics(a, cfg, LocalTime.of(16, 30));

        assertEquals(390, a.getActualWorkingMinutes());
        assertEquals("06:30", a.getWorkingHoursFormatted());
        assertEquals("01:30", a.getShortfallHoursFormatted());
        assertEquals("01:30", a.getRemainingHoursFormatted());
        assertEquals("SHORTFALL", a.getWorkStatus());
    }

    @Test
    void moreThanEightHoursRecordsOvertimeSeparately() {
        WorkScheduleConfig cfg = new WorkScheduleConfig();
        cfg.setRequiredDailyMinutes(480);
        cfg.setBreakTrackingEnabled(true);

        Attendance a = new Attendance();
        a.setCheckInTime(LocalTime.of(9, 0));
        a.setCheckOutTime(LocalTime.of(19, 30));
        a.setBreakMinutes(60);
        a.setStatus("PRESENT");

        svc.applyWorkingHourMetrics(a, cfg, LocalTime.of(19, 30));

        assertEquals(570, a.getActualWorkingMinutes());
        assertEquals("09:30", a.getWorkingHoursFormatted());
        assertEquals("01:30", a.getOvertimeHoursFormatted());
        assertEquals("00:00", a.getRemainingHoursFormatted());
        assertEquals("OVERTIME", a.getWorkStatus());
    }
}
