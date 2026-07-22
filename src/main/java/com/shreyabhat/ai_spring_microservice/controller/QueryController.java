package com.shreyabhat.ai_spring_microservice.controller;

import com.shreyabhat.ai_spring_microservice.dto.QueryRequest;
import com.shreyabhat.ai_spring_microservice.dto.QueryResponse;
import com.shreyabhat.ai_spring_microservice.service.QueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api")
@Tag(name = "Query", description = "Submit prompts to the configured LLM")
public class QueryController {

    private final QueryService queryService;

    public QueryController(QueryService queryService) {
        this.queryService = queryService;
    }

    @Operation(summary = "Submit a prompt to the LLM and persist the result")
    @ApiResponse(responseCode = "200", description = "Query processed successfully")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "502", description = "Upstream LLM provider error")
    @PostMapping("/query")
    public Mono<ResponseEntity<QueryResponse>> query(@Valid @RequestBody QueryRequest request) {
        return queryService.processQuery(request)
                .map(response -> ResponseEntity.status(HttpStatus.OK).body(response));
    }
}
