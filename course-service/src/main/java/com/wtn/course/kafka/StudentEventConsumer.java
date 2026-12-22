package com.wtn.course.kafka;

import com.wtn.course.dto.StudentEvent;
import com.wtn.course.entity.StudentEventLog;
import com.wtn.course.repository.StudentEventLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class StudentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(StudentEventConsumer.class);

    private final StudentEventLogRepository eventLogRepository;

    public StudentEventConsumer(StudentEventLogRepository eventLogRepository) {
        this.eventLogRepository = eventLogRepository;
    }

    @KafkaListener(
            topics = "${app.kafka.topic.student-events:student-events}",
            groupId = "${spring.kafka.consumer.group-id:course-service-group}"
    )
    public void consumeStudentEvent(StudentEvent event) {
        log.info("Course Service received Kafka event [{}] for studentId={}, name={}",
                event.getEventType(), event.getStudentId(), event.getStudentName());

        StudentEventLog logEntry = new StudentEventLog();
        logEntry.setEventId(event.getEventId() != null ? event.getEventId() : "N/A");
        logEntry.setEventType(event.getEventType() != null ? event.getEventType() : "UNKNOWN");
        logEntry.setStudentId(event.getStudentId() != null ? event.getStudentId() : 0L);
        logEntry.setStudentName(event.getStudentName() != null ? event.getStudentName() : "Unknown");
        logEntry.setStudentEmail(event.getEmail() != null ? event.getEmail() : "unknown@student.edu");
        logEntry.setDepartment(event.getDepartment() != null ? event.getDepartment() : "General");
        logEntry.setConsumerService("course-service");

        eventLogRepository.save(logEntry);
    }
}
