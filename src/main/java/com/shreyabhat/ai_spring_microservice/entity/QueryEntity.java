package com.shreyabhat.ai_spring_microservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "queries")
public class QueryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Lob
    @Column(name = "prompt", nullable = false)
    private String prompt;

    @Lob
    @Column(name = "response")
    private String response;

    @Column(name = "tokens_used")
    private Integer tokensUsed;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected QueryEntity() {
        // required by JPA
    }

    public QueryEntity(String userId, String prompt, String response, Integer tokensUsed, Instant createdAt) {
        this.userId = userId;
        this.prompt = prompt;
        this.response = response;
        this.tokensUsed = tokensUsed;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getResponse() {
        return response;
    }

    public Integer getTokensUsed() {
        return tokensUsed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
