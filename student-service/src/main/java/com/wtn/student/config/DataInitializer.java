package com.wtn.student.config;

import com.wtn.student.entity.Department;
import com.wtn.student.entity.Role;
import com.wtn.student.entity.User;
import com.wtn.student.repository.DepartmentRepository;
import com.wtn.student.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           DepartmentRepository departmentRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedDepartments();
    }

    private void seedUsers() {
        ensureUser("admin", "admin@kluniversity.in", "System Administrator", Role.ADMIN, "Administration");
        
    }

    private void ensureUser(String username, String email, String fullName, Role role, String department) {
        final String brokenSeedHash = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
        userRepository.findByUsernameIgnoreCase(username).ifPresentOrElse(existing -> {
            boolean dirty = false;
            if (!existing.isActive()) {
                existing.setActive(true);
                dirty = true;
            }
            if (brokenSeedHash.equals(existing.getPassword())) {
                existing.setPassword(passwordEncoder.encode("Password@123"));
                dirty = true;
            }
            if (dirty) {
                userRepository.save(existing);
            }
        }, () -> createUser(username, email, fullName, role, department));
    }

    private void createUser(String username, String email, String fullName, Role role, String department) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("Password@123"));
        user.setFullName(fullName);
        user.setRole(role);
        user.setDepartment(department);
        user.setActive(true);
        userRepository.save(user);
    }

    private void seedDepartments() {
        if (departmentRepository.count() == 0) {
            List<Department> defaults = List.of(
                    buildDepartment("CSE", "Computer Science", "Dr. Arvind Krishnan", "AI, Cloud, and Full-Stack Systems."),
                    buildDepartment("ECE", "Electronics & Communication", "Dr. Meera Nair", "Electronics, Embedded Systems, and VLSI."),
                    buildDepartment("IT", "Information Technology", "Dr. Rajeshwar Rao", "Cybersecurity, Cloud, and Data Analytics."),
                    buildDepartment("MECH", "Mechanical Engineering", "Dr. Suresh Kulkarni", "Robotics, Manufacturing, and CAD/CAM."),
                    buildDepartment("EEE", "Electrical Engineering", "Dr. Kavitha Subramanian", "Power Systems and Smart Grids.")
            );
            departmentRepository.saveAll(defaults);
        }
    }

    private Department buildDepartment(String code, String name, String hod, String desc) {
        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setHeadOfDepartment(hod);
        d.setDescription(desc);
        return d;
    }

    
        
    

       
}
