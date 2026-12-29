package com.ems.leave.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Clean-data mode: no fake leave requests or leave balances are pre-seeded.
 * Leave balances are initialized on demand per real employee when queried or applied.
 */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Override
    public void run(String... args) {
        log.info("LeaveService started in clean-data mode (no fake leave requests seeded).");
    }
}
