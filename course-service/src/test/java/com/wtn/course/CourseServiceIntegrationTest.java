package com.wtn.course;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wtn.course.dto.CourseRequest;
import com.wtn.course.dto.StudentEvent;
import com.wtn.course.kafka.StudentEventConsumer;
import com.wtn.course.repository.StudentEventLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CourseServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentEventConsumer studentEventConsumer;

    @Autowired
    private StudentEventLogRepository eventLogRepository;

    @Test
    void courseCrudAndKafkaConsumerFlow() throws Exception {
        CourseRequest req = new CourseRequest();
        req.setCourseCode("CS499");
        req.setCourseName("Spring Cloud Gateway & Resilience4J");
        req.setDepartment("Computer Science");
        req.setCredits(4);
        req.setInstructor("Prof. Vikram");

        String responseJson = mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseCode").value("CS499"))
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(responseJson).get("id").asLong();

        mockMvc.perform(get("/api/courses?search=Gateway"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].courseCode").value("CS499"));

        // Verify Kafka consumer persists student registration event
        StudentEvent event = new StudentEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType("STUDENT_REGISTERED");
        event.setStudentId(101L);
        event.setStudentName("Kafka Test Student");
        event.setEmail("kafka.student@edu.in");
        event.setDepartment("Computer Science");
        event.setTimestamp(LocalDateTime.now());

        studentEventConsumer.consumeStudentEvent(event);
        assertThat(eventLogRepository.findTop20ByOrderByReceivedAtDesc())
                .anyMatch(e -> "Kafka Test Student".equals(e.getStudentName()));

        mockMvc.perform(delete("/api/courses/" + id))
                .andExpect(status().isOk());
    }
}
