package com.shreyabhat.ai_spring_microservice.exception;

public class OpenAiServiceException extends RuntimeException {

    public OpenAiServiceException(String message) {
        super(message);
    }

    public OpenAiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
