package com.shreyabhat.ai_spring_microservice.controller;

import com.shreyabhat.ai_spring_microservice.dto.QueryResponse;
import com.shreyabhat.ai_spring_microservice.exception.OpenAiServiceException;
import com.shreyabhat.ai_spring_microservice.service.QueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import reactor.core.publisher.Mono;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(QueryController.class)
class QueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QueryService queryService;

    @Test
    void query_returnsOk_forValidRequest() throws Exception {
        when(queryService.processQuery(any())).thenReturn(
                Mono.just(new QueryResponse(1L, "hi there", 7, Instant.parse("2026-01-01T00:00:00Z"))));

        MvcResult result = mockMvc.perform(post("/api/query")
                        .contentType("application/json")
                        .content("{\"userId\":\"user-1\",\"prompt\":\"hello\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("hi there"))
                .andExpect(jsonPath("$.tokensUsed").value(7));
    }

    @Test
    void query_returnsBadRequest_whenPromptBlank() throws Exception {
        mockMvc.perform(post("/api/query")
                        .contentType("application/json")
                        .content("{\"userId\":\"user-1\",\"prompt\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void query_returnsBadGateway_whenUpstreamFails() throws Exception {
        when(queryService.processQuery(any())).thenReturn(Mono.error(new OpenAiServiceException("upstream down")));

        MvcResult result = mockMvc.perform(post("/api/query")
                        .contentType("application/json")
                        .content("{\"userId\":\"user-1\",\"prompt\":\"hello\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("upstream down"));
    }
}
