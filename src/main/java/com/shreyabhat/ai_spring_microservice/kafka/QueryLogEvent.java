package com.shreyabhat.ai_spring_microservice.kafka;

import java.time.Instant;

public record QueryLogEvent(
        Instant timestamp,
        String userId,
        int promptLength,
        String status,
        Integer tokensUsed,
        String model
) {
}
