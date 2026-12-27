package com.ems.department.config;

import com.ems.department.entity.Department;
import com.ems.department.repository.DepartmentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

/**
 * Optional demo seed ONLY — disabled by default. Activate explicitly with profile "seed".
 */
@Component
@Profile("seed")
public class DataInitializer implements CommandLineRunner {
    private final DepartmentRepository repo;
    public DataInitializer(DepartmentRepository repo) { this.repo = repo; }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;
        seed("SE", "Software Engineering", "Full-stack product engineering and enterprise delivery.", "Bengaluru", new BigDecimal("18500000.00"));
        seed("HR", "Human Resources", "Talent acquisition, employee relations, and people operations.", "Bengaluru", new BigDecimal("6200000.00"));
        seed("FIN", "Finance and Accounts", "Corporate accounting, payroll processing, and compliance.", "Bengaluru", new BigDecimal("5400000.00"));
        seed("IT", "Information Technology", "Internal IT infrastructure and service desk.", "Hyderabad", new BigDecimal("9800000.00"));
        seed("CLD", "Cloud Computing", "Cloud migrations, Kubernetes platforms, and SRE.", "Pune", new BigDecimal("14200000.00"));
        seed("SEC", "Cybersecurity", "SOC operations, IAM governance, and VAPT audits.", "Chennai", new BigDecimal("8900000.00"));
        seed("DA", "Data Analytics", "BI reporting, ETL pipelines, and AI/ML solutions.", "Hyderabad", new BigDecimal("11600000.00"));
        seed("QA", "Quality Assurance", "Automated testing and release quality engineering.", "Noida", new BigDecimal("7400000.00"));
        seed("PMO", "Project Management", "Agile delivery governance and program management.", "Bengaluru", new BigDecimal("8100000.00"));
    }

    private void seed(String code, String name, String desc, String location, BigDecimal budget) {
        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setDescription(desc);
        d.setLocation(location);
        d.setBudget(budget);
        d.setActive(true);
        repo.save(d);
    }
}
