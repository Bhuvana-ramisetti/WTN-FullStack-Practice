package com.ems.payroll.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Clean-data mode: no fake salary structures, payroll records, or payslips are seeded.
 * Admin configures real salary structures per employee/manager and processes real payroll.
 */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Override
    public void run(String... args) {
        log.info("PayrollService started in clean-data mode (no fake salaries or payslips seeded).");
    }
}
