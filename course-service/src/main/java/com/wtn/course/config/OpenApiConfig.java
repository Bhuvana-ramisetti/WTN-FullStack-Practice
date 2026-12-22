package com.wtn.course.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI courseServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Student Management System - Course Service API")
                        .description("Wipro TalentNext Full-Stack Project: Course Management, Student-Course Enrollment & Kafka Consumer")
                        .version("1.0.0"));
    }
}
