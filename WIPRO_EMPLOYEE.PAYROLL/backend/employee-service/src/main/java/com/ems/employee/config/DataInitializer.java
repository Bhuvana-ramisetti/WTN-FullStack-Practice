package com.ems.employee.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Production clean boot: no fake employees or sample performance reviews are seeded.
 * Real employees appear when registered publicly or created by Admin.
 * Optional sample SQL lives in database/optional-demo-seed.sql.
 */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Override
    public void run(String... args) {
        log.info("EmployeeService started in clean-data mode (no fake employees or reviews seeded).");
    }
}
