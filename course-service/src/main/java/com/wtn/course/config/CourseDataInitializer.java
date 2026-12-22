
package com.wtn.course.config;

import com.wtn.course.entity.Course;
import com.wtn.course.repository.CourseRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CourseDataInitializer implements CommandLineRunner {

    private final CourseRepository courseRepository;

    public CourseDataInitializer(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Override
    public void run(String... args) {
        if (courseRepository.count() == 0) {
            List<Course> courses = List.of(
                    build("CS301", "Enterprise Java & Spring Boot", "Computer Science", 4, "Faculty To Be Assigned", "Spring Boot, JPA, REST APIs, and Microservices."),
                    build("CS302", "React & Modern Frontend Engineering", "Computer Science", 4, "Faculty To Be Assigned", "Component architecture, Hooks, Router, and Axios."),
                    build("IT305", "Cloud & Distributed Systems", "Information Technology", 3, "Faculty To Be Assigned", "Service Discovery, API Gateway, Resilience4J, and Kafka."),
                    build("EC204", "Digital Signal Processing", "Electronics & Communication", 4, "Faculty To Be Assigned", "Discrete-time signals, FFT, and DSP systems."),
                    build("ME210", "Industrial Robotics & Automation", "Mechanical Engineering", 3, "Faculty To Be Assigned", "Kinematics, actuators, and robotics."),
                    build("EE202", "Power Electronics & Drives", "Electrical Engineering", 4, "Faculty To Be Assigned", "Converters, inverters, and smart grid control.")
            );

            courseRepository.saveAll(courses);
        }
    }

    private Course build(String code, String name, String dept,
                         int credits, String instructor, String desc) {
        Course c = new Course();
        c.setCourseCode(code);
        c.setCourseName(name);
        c.setDepartment(dept);
        c.setCredits(credits);
        c.setInstructor(instructor);
        c.setDescription(desc);
        return c;
    }
}
