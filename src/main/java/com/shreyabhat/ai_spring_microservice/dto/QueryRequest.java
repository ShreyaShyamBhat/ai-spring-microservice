package com.shreyabhat.ai_spring_microservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload for an AI query")
public record QueryRequest(

        @Schema(description = "Identifier of the requesting user", example = "user-123")
        @NotBlank(message = "userId must not be blank")
        String userId,

        @Schema(description = "Prompt to send to the LLM", example = "Summarize the theory of relativity in one paragraph")
        @NotBlank(message = "prompt must not be blank")
        @Size(max = 4000, message = "prompt must not exceed 4000 characters")
        String prompt
) {
}
