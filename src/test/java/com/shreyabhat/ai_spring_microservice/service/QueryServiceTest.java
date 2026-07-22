package com.shreyabhat.ai_spring_microservice.service;

import com.shreyabhat.ai_spring_microservice.client.OpenAiClient;
import com.shreyabhat.ai_spring_microservice.dto.QueryRequest;
import com.shreyabhat.ai_spring_microservice.dto.openai.OpenAiResponse;
import com.shreyabhat.ai_spring_microservice.entity.QueryEntity;
import com.shreyabhat.ai_spring_microservice.exception.OpenAiServiceException;
import com.shreyabhat.ai_spring_microservice.kafka.QueryLogEvent;
import com.shreyabhat.ai_spring_microservice.kafka.QueryLogProducer;
import com.shreyabhat.ai_spring_microservice.repository.QueryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryServiceTest {

    @Mock
    private OpenAiClient openAiClient;
    @Mock
    private QueryRepository queryRepository;
    @Mock
    private QueryLogProducer queryLogProducer;

    private QueryService queryService;

    @BeforeEach
    void setUp() {
        queryService = new QueryService(openAiClient, queryRepository, queryLogProducer, "gpt-4o");
    }

    @Test
    void processQuery_savesEntityAndLogsSuccess() {
        QueryRequest request = new QueryRequest("user-1", "hello");
        OpenAiResponse openAiResponse = new OpenAiResponse(
                List.of(new OpenAiResponse.Choice(new OpenAiResponse.Message("assistant", "hi there"), "stop")),
                new OpenAiResponse.Usage(3, 4, 7));
        when(openAiClient.getCompletion("hello")).thenReturn(Mono.just(openAiResponse));
        when(queryRepository.save(any(QueryEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StepVerifier.create(queryService.processQuery(request))
                .assertNext(response -> {
                    assertEquals("hi there", response.response());
                    assertEquals(7, response.tokensUsed());
                })
                .verifyComplete();

        ArgumentCaptor<QueryLogEvent> eventCaptor = ArgumentCaptor.forClass(QueryLogEvent.class);
        verify(queryLogProducer).logAsync(eventCaptor.capture());
        assertEquals("SUCCESS", eventCaptor.getValue().status());
        assertEquals("user-1", eventCaptor.getValue().userId());
        assertEquals(7, eventCaptor.getValue().tokensUsed());
    }

    @Test
    void processQuery_logsFailure_whenOpenAiCallFails() {
        QueryRequest request = new QueryRequest("user-2", "hello");
        when(openAiClient.getCompletion("hello"))
                .thenReturn(Mono.error(new OpenAiServiceException("boom")));

        StepVerifier.create(queryService.processQuery(request))
                .expectErrorMatches(t -> t instanceof OpenAiServiceException && t.getMessage().equals("boom"))
                .verify();

        ArgumentCaptor<QueryLogEvent> eventCaptor = ArgumentCaptor.forClass(QueryLogEvent.class);
        verify(queryLogProducer).logAsync(eventCaptor.capture());
        assertEquals("FAILURE", eventCaptor.getValue().status());
        assertEquals("user-2", eventCaptor.getValue().userId());
    }
}
