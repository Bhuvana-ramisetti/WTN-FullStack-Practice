package com.wtn.marks.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class MarksDataInitializer implements CommandLineRunner {

    @Override
    public void run(String... args) {
        // No demo marks will be inserted.
        // Marks will be added only by authorized faculty.
    }
}