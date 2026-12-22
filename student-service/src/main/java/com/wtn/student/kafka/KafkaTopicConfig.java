package com.wtn.student.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topic.student-events:student-events}")
    private String studentEventsTopic;

    @Bean
    public NewTopic studentEventsTopic() {
        return TopicBuilder.name(studentEventsTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
