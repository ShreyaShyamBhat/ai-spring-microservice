package com.shreyabhat.ai_spring_microservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class QueryLogProducer {

    private static final Logger log = LoggerFactory.getLogger(QueryLogProducer.class);

    private final KafkaTemplate<String, QueryLogEvent> kafkaTemplate;
    private final String topic;

    public QueryLogProducer(KafkaTemplate<String, QueryLogEvent> kafkaTemplate,
                             @Value("${app.kafka.topic.query-logs}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void logAsync(QueryLogEvent event) {
        kafkaTemplate.send(topic, event.userId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("Failed to publish query log event to topic {}", topic, ex);
                    } else {
                        log.debug("Published query log event to topic {} at offset {}",
                                topic, result.getRecordMetadata().offset());
                    }
                });
    }
}
