package com.wtn.student.kafka;

import com.wtn.student.dto.StudentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class StudentEventProducer {

    private static final Logger log = LoggerFactory.getLogger(StudentEventProducer.class);

    private final KafkaTemplate<String, StudentEvent> kafkaTemplate;

    @Value("${app.kafka.topic.student-events:student-events}")
    private String studentEventsTopic;

    public StudentEventProducer(KafkaTemplate<String, StudentEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishStudentEvent(StudentEvent event) {
        CompletableFuture.runAsync(() -> {
            try {
                kafkaTemplate.send(studentEventsTopic, String.valueOf(event.getStudentId()), event)
                        .whenComplete((result, ex) -> {
                            if (ex != null) {
                                log.warn("Kafka broker unavailable or failed publishing event [{}]: {}",
                                        event.getEventType(), ex.getMessage());
                            } else if (result != null) {
                                log.info("Published Kafka event [{}] for studentId={} to topic={} partition={} offset={}",
                                        event.getEventType(),
                                        event.getStudentId(),
                                        studentEventsTopic,
                                        result.getRecordMetadata().partition(),
                                        result.getRecordMetadata().offset());
                            }
                        });
            } catch (Exception ex) {
                log.warn("Could not publish Kafka student event [{}]: {}", event.getEventType(), ex.getMessage());
            }
        });
    }
}
