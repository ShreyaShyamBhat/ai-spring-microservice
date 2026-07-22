package com.shreyabhat.ai_spring_microservice.service;

import com.shreyabhat.ai_spring_microservice.client.OpenAiClient;
import com.shreyabhat.ai_spring_microservice.dto.QueryRequest;
import com.shreyabhat.ai_spring_microservice.dto.QueryResponse;
import com.shreyabhat.ai_spring_microservice.dto.openai.OpenAiResponse;
import com.shreyabhat.ai_spring_microservice.entity.QueryEntity;
import com.shreyabhat.ai_spring_microservice.kafka.QueryLogEvent;
import com.shreyabhat.ai_spring_microservice.kafka.QueryLogProducer;
import com.shreyabhat.ai_spring_microservice.repository.QueryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;

@Service
public class QueryService {

    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILURE = "FAILURE";

    private final OpenAiClient openAiClient;
    private final QueryRepository queryRepository;
    private final QueryLogProducer queryLogProducer;
    private final String model;

    public QueryService(OpenAiClient openAiClient,
                         QueryRepository queryRepository,
                         QueryLogProducer queryLogProducer,
                         @Value("${openai.api.model}") String model) {
        this.openAiClient = openAiClient;
        this.queryRepository = queryRepository;
        this.queryLogProducer = queryLogProducer;
        this.model = model;
    }

    public Mono<QueryResponse> processQuery(QueryRequest request) {
        return openAiClient.getCompletion(request.prompt())
                .flatMap(openAiResponse -> persist(request, openAiResponse))
                .doOnSuccess(response -> logEvent(request, response.tokensUsed(), STATUS_SUCCESS))
                .doOnError(error -> logEvent(request, null, STATUS_FAILURE));
    }

    private Mono<QueryResponse> persist(QueryRequest request, OpenAiResponse openAiResponse) {
        String content = openAiResponse.choices().isEmpty()
                ? ""
                : openAiResponse.choices().get(0).message().content();
        Integer tokensUsed = openAiResponse.usage() != null ? openAiResponse.usage().total_tokens() : null;

        return Mono.fromCallable(() -> {
                    QueryEntity saved = queryRepository.save(new QueryEntity(
                            request.userId(), request.prompt(), content, tokensUsed, Instant.now()));
                    return new QueryResponse(saved.getId(), saved.getResponse(), saved.getTokensUsed(), saved.getCreatedAt());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private void logEvent(QueryRequest request, Integer tokensUsed, String status) {
        queryLogProducer.logAsync(new QueryLogEvent(
                Instant.now(), request.userId(), request.prompt().length(), status, tokensUsed, model));
    }
}
