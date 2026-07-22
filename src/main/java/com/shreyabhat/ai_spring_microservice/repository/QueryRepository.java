package com.shreyabhat.ai_spring_microservice.repository;

import com.shreyabhat.ai_spring_microservice.entity.QueryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QueryRepository extends JpaRepository<QueryEntity, Long> {
}
