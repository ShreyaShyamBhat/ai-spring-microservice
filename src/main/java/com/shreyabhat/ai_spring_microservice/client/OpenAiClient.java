package com.shreyabhat.ai_spring_microservice.client;

import com.shreyabhat.ai_spring_microservice.dto.openai.OpenAiRequest;
import com.shreyabhat.ai_spring_microservice.dto.openai.OpenAiResponse;
import com.shreyabhat.ai_spring_microservice.exception.OpenAiServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@Service
public class OpenAiClient {

    private static final String RATE_LIMIT_MARKER = "Rate limit";

    private final WebClient webClient;

    @Value("${openai.api.model}")
    private String model;

    public OpenAiClient(WebClient.Builder builder,
                         @Value("${openai.api.url}") String url,
                         @Value("${openai.api.key}") String key) {
        this.webClient = builder
                .baseUrl(url)
                .defaultHeader("Authorization", "Bearer " + key)
                .build();
    }

    public Mono<OpenAiResponse> getCompletion(String prompt) {
        return webClient.post()
                .bodyValue(new OpenAiRequest(model, prompt))
                .retrieve()
                // 1. Handle Rate Limits (429) and Server Errors (5xx)
                .onStatus(HttpStatusCode::isError, response -> {
                    if (response.statusCode().value() == 429) {
                        return Mono.error(new OpenAiServiceException(RATE_LIMIT_MARKER + " exceeded"));
                    }
                    return Mono.error(new OpenAiServiceException("OpenAI API error: " + response.statusCode()));
                })
                .bodyToMono(OpenAiResponse.class)
                // 2. Exponential Backoff
                .retryWhen(Retry.backoff(3, Duration.ofSeconds(2)) // Retry 3 times, start at 2s
                        .filter(throwable -> throwable.getMessage() != null && throwable.getMessage().contains(RATE_LIMIT_MARKER)) // Only retry if it's a rate limit
                        .onRetryExhaustedThrow((spec, signal) -> new OpenAiServiceException("Max retries reached", signal.failure())));
    }
}
