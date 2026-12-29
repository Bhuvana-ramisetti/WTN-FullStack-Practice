package com.ems.attendance.config;

import com.ems.attendance.entity.WorkScheduleConfig;
import com.ems.attendance.repository.WorkScheduleConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

/**
 * Initializes ONLY the system WorkScheduleConfig (8-hour daily shift, 1-hour break).
 * No fake attendance records are ever generated automatically.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private final WorkScheduleConfigRepository scheduleRepo;

    public DataInitializer(WorkScheduleConfigRepository scheduleRepo) {
        this.scheduleRepo = scheduleRepo;
    }

    @Override
    public void run(String... args) {
        if (scheduleRepo.count() == 0) {
            WorkScheduleConfig cfg = new WorkScheduleConfig();
            cfg.setRequiredDailyMinutes(480); // 8 hours
            cfg.setDefaultBreakMinutes(60);   // 1 hour break
            cfg.setBreakTrackingEnabled(true);
            cfg.setShiftStartTime(LocalTime.of(9, 0));
            cfg.setShiftEndTime(LocalTime.of(18, 0));
            cfg.setLateThresholdMinutes(30);
            cfg.setUpdatedBy("System");
            scheduleRepo.save(cfg);
            log.info("Initialized default WorkScheduleConfig: 08:00 required, 01:00 break, 09:00-18:00 shift.");
        }
    }
}
