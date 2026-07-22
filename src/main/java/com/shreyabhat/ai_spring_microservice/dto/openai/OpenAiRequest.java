package com.shreyabhat.ai_spring_microservice.dto.openai;

import java.util.List;
import java.util.ArrayList;

public record OpenAiRequest(String model, List<Message> messages) {
    public OpenAiRequest(String model, String userPrompt) {
        this(model, List.of(new Message("user", userPrompt)));
    }

    public record Message(String role, String content) {}
}