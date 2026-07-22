package com.shreyabhat.ai_spring_microservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = "ai-query-logs")
class AiSpringMicroserviceApplicationTests {

	@Test
	void contextLoads() {
	}

}
