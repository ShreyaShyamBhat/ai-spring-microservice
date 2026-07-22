package com.shreyabhat.ai_spring_microservice.kafka;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryLogProducerTest {

    @Mock
    private KafkaTemplate<String, QueryLogEvent> kafkaTemplate;

    private static final String TOPIC = "ai-query-logs";

    @Test
    void logAsync_sendsEventToConfiguredTopic() {
        QueryLogProducer producer = new QueryLogProducer(kafkaTemplate, TOPIC);
        QueryLogEvent event = new QueryLogEvent(Instant.now(), "user-1", 5, "SUCCESS", 7, "gpt-4o");

        RecordMetadata metadata = new RecordMetadata(new TopicPartition(TOPIC, 0), 0, 0, 0, 0, 0);
        SendResult<String, QueryLogEvent> sendResult = mock(SendResult.class);
        when(sendResult.getRecordMetadata()).thenReturn(metadata);
        when(kafkaTemplate.send(eq(TOPIC), eq("user-1"), eq(event)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

        producer.logAsync(event);

        ArgumentCaptor<QueryLogEvent> captor = ArgumentCaptor.forClass(QueryLogEvent.class);
        verify(kafkaTemplate).send(eq(TOPIC), eq("user-1"), captor.capture());
        assertEquals(event, captor.getValue());
    }

    @Test
    void logAsync_doesNotThrow_whenSendFails() {
        QueryLogProducer producer = new QueryLogProducer(kafkaTemplate, TOPIC);
        QueryLogEvent event = new QueryLogEvent(Instant.now(), "user-2", 5, "FAILURE", null, "gpt-4o");

        CompletableFuture<SendResult<String, QueryLogEvent>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("kafka unavailable"));
        when(kafkaTemplate.send(eq(TOPIC), eq("user-2"), eq(event))).thenReturn(failed);

        producer.logAsync(event);

        verify(kafkaTemplate).send(eq(TOPIC), eq("user-2"), eq(event));
    }
}
