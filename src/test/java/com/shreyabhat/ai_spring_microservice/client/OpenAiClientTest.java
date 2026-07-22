package com.shreyabhat.ai_spring_microservice.client;

import com.shreyabhat.ai_spring_microservice.exception.OpenAiServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenAiClientTest {

    private static final String SUCCESS_BODY = """
            {
              "choices": [{"message": {"role": "assistant", "content": "Hello there"}, "finish_reason": "stop"}],
              "usage": {"prompt_tokens": 5, "completion_tokens": 3, "total_tokens": 8}
            }
            """;

    private ExchangeFunction exchangeFunction;
    private OpenAiClient openAiClient;

    @BeforeEach
    void setUp() {
        exchangeFunction = mock(ExchangeFunction.class);
        WebClient.Builder builder = WebClient.builder().exchangeFunction(exchangeFunction);
        openAiClient = new OpenAiClient(builder, "https://api.openai.test/v1/chat/completions", "test-key");
        ReflectionTestUtils.setField(openAiClient, "model", "gpt-4o");
    }

    @Test
    void getCompletion_returnsParsedResponse_onSuccess() {
        when(exchangeFunction.exchange(any())).thenReturn(Mono.just(successResponse()));

        StepVerifier.create(openAiClient.getCompletion("hi"))
                .assertNext(response -> {
                    assertEquals("Hello there", response.choices().get(0).message().content());
                    assertEquals(8, response.usage().total_tokens());
                })
                .verifyComplete();
    }

    @Test
    void getCompletion_retriesOnRateLimit_thenSucceeds() {
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.just(ClientResponse.create(HttpStatus.TOO_MANY_REQUESTS).build()))
                .thenReturn(Mono.just(successResponse()));

        StepVerifier.withVirtualTime(() -> openAiClient.getCompletion("hi"))
                .expectSubscription()
                .thenAwait(Duration.ofSeconds(5))
                .assertNext(response -> assertEquals("Hello there", response.choices().get(0).message().content()))
                .verifyComplete();
    }

    @Test
    void getCompletion_exhaustsRetries_whenAlwaysRateLimited() {
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.just(ClientResponse.create(HttpStatus.TOO_MANY_REQUESTS).build()));

        StepVerifier.withVirtualTime(() -> openAiClient.getCompletion("hi"))
                .expectSubscription()
                .thenAwait(Duration.ofSeconds(30))
                .expectErrorMatches(throwable -> throwable instanceof OpenAiServiceException
                        && throwable.getMessage().contains("Max retries reached"))
                .verify();
    }

    @Test
    void getCompletion_propagatesError_onNonRateLimitFailure() {
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.just(ClientResponse.create(HttpStatus.INTERNAL_SERVER_ERROR).build()));

        StepVerifier.create(openAiClient.getCompletion("hi"))
                .expectErrorMatches(throwable -> throwable instanceof OpenAiServiceException
                        && throwable.getMessage().contains("500"))
                .verify();
    }

    private ClientResponse successResponse() {
        return ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body(SUCCESS_BODY)
                .build();
    }
}
