package com.shreyabhat.ai_spring_microservice.repository;

import com.shreyabhat.ai_spring_microservice.entity.QueryEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class QueryRepositoryTest {

    @Autowired
    private QueryRepository queryRepository;

    @Test
    void save_persistsAndAssignsId() {
        QueryEntity entity = new QueryEntity("user-1", "prompt text", "response text", 42, Instant.now());

        QueryEntity saved = queryRepository.save(entity);

        assertTrue(saved.getId() != null);
        Optional<QueryEntity> found = queryRepository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("user-1", found.get().getUserId());
        assertEquals(42, found.get().getTokensUsed());
    }
}
