package com.wtn.marks;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wtn.marks.dto.MarkRequest;
import com.wtn.marks.dto.StudentEvent;
import com.wtn.marks.kafka.MarksStudentEventConsumer;
import com.wtn.marks.repository.StudentEventLogRepository;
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
class MarksServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MarksStudentEventConsumer consumer;

    @Autowired
    private StudentEventLogRepository eventLogRepository;

    @Test
    void marksCrudSummaryAndKafkaConsumerFlow() throws Exception {
        MarkRequest req = new MarkRequest();
        req.setStudentId(99L);
        req.setCourseId(1L);
        req.setCourseName("Spring Boot Microservices");
        req.setExamType("MIDTERM");
        req.setMarksObtained(92.0);
        req.setMaxMarks(100.0);
        req.setRemarks("Great work");

        String response = mockMvc.perform(post("/api/marks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PASS"))
                .andExpect(jsonPath("$.grade").value("O"))
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/api/marks/student/99/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMarks").value(92.0))
                .andExpect(jsonPath("$.overallStatus").value("PASS"));

        StudentEvent event = new StudentEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType("STUDENT_REGISTERED");
        event.setStudentId(99L);
        event.setStudentName("Marks Kafka Student");
        event.setEmail("marks.kafka@edu.in");
        event.setDepartment("IT");
        event.setTimestamp(LocalDateTime.now());
        consumer.consumeStudentEvent(event);

        assertThat(eventLogRepository.findTop20ByOrderByReceivedAtDesc())
                .anyMatch(e -> "Marks Kafka Student".equals(e.getStudentName()));

        mockMvc.perform(delete("/api/marks/" + id))
                .andExpect(status().isOk());
    }
}
