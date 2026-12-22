package com.wtn.marks.kafka;

import com.wtn.marks.dto.StudentEvent;
import com.wtn.marks.entity.StudentEventLog;
import com.wtn.marks.repository.StudentEventLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class MarksStudentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(MarksStudentEventConsumer.class);

    private final StudentEventLogRepository eventLogRepository;

    public MarksStudentEventConsumer(StudentEventLogRepository eventLogRepository) {
        this.eventLogRepository = eventLogRepository;
    }

    @KafkaListener(
            topics = "${app.kafka.topic.student-events:student-events}",
            groupId = "${spring.kafka.consumer.group-id:marks-service-group}"
    )
    public void consumeStudentEvent(StudentEvent event) {
        log.info("Marks Service received Kafka event [{}] for studentId={}, name={}",
                event.getEventType(), event.getStudentId(), event.getStudentName());

        StudentEventLog logEntry = new StudentEventLog();
        logEntry.setEventId(event.getEventId() != null ? event.getEventId() : "N/A");
        logEntry.setEventType(event.getEventType() != null ? event.getEventType() : "UNKNOWN");
        logEntry.setStudentId(event.getStudentId() != null ? event.getStudentId() : 0L);
        logEntry.setStudentName(event.getStudentName() != null ? event.getStudentName() : "Unknown");
        logEntry.setStudentEmail(event.getEmail() != null ? event.getEmail() : "unknown@student.edu");
        logEntry.setDepartment(event.getDepartment() != null ? event.getDepartment() : "General");
        logEntry.setConsumerService("marks-service");

        eventLogRepository.save(logEntry);
    }
}
