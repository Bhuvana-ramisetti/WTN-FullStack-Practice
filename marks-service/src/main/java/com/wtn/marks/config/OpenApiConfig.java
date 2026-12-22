package com.wtn.marks.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI marksServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Student Management System - Marks Service API")
                        .description("Wipro TalentNext Full-Stack Project: Marks Management, Total/Average & Pass/Fail Analytics")
                        .version("1.0.0"));
    }
}
