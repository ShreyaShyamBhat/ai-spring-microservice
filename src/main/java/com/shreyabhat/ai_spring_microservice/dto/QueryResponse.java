package com.shreyabhat.ai_spring_microservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Response payload for an AI query")
public record QueryResponse(

        @Schema(description = "Persisted query id", example = "42")
        Long id,

        @Schema(description = "LLM-generated response text")
        String response,

        @Schema(description = "Total tokens consumed by the request", example = "128")
        Integer tokensUsed,

        @Schema(description = "Timestamp the query was recorded")
        Instant createdAt
) {
}
