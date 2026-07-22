# AI-Powered Spring Boot Microservice

A REST API that proxies prompts to an LLM (OpenAI-compatible), persists query history in PostgreSQL, and asynchronously logs every request to Kafka. Built on Spring Boot 4 / Spring Framework 7, with Docker and Kubernetes deployment artifacts included.

## Architecture

```
                 ┌─────────────────┐
   Client  ───▶  │  QueryController │  POST /api/query
                 └────────┬─────────┘
                          │
                          ▼
                 ┌─────────────────┐        ┌──────────────┐
                 │   QueryService   │ ─────▶ │  OpenAiClient │ ──▶ OpenAI-compatible LLM API
                 └────────┬─────────┘        └──────────────┘
                          │
             ┌────────────┼─────────────┐
             ▼                          ▼
   ┌───────────────────┐      ┌──────────────────┐
   │  QueryRepository    │      │  QueryLogProducer │
   │  (PostgreSQL, JPA)   │      │  (Kafka producer)  │
   └───────────────────┘      └────────┬─────────┘
                                         ▼
                                topic: ai-query-logs
```

- **Controller**: validates the request and returns a `Mono<QueryResponse>` (Spring MVC natively supports reactive return types).
- **Service**: calls the LLM, persists the result (offloaded to `Schedulers.boundedElastic()` so JPA's blocking I/O doesn't block the reactive pipeline), and fires an async Kafka log event regardless of success/failure.
- **OpenAiClient**: `WebClient`-based, with exponential backoff retry on HTTP 429 (rate limiting).

## Tech stack

| Concern | Choice |
|---|---|
| Framework | Spring Boot 4.0.5 / Spring Framework 7 |
| Web | Spring MVC (servlet) + WebClient (reactive HTTP client only) |
| Persistence | Spring Data JPA + PostgreSQL |
| Messaging | Spring Kafka |
| Validation | Jakarta Bean Validation |
| Docs | springdoc-openapi (OpenAPI 3 / Swagger UI) |
| Observability | Spring Boot Actuator |
| Tests | JUnit 5, Mockito, Reactor `StepVerifier`, `@WebMvcTest`, `@DataJpaTest`, `@EmbeddedKafka` |
| Coverage | JaCoCo, enforced at 90% line coverage on business logic (`verify` phase) |

## Prerequisites

- JDK 21
- Docker (for `docker-compose` local infra, and for building the container image)
- kubectl + a local cluster (Minikube or Kind) for the Kubernetes steps
- An OpenAI-compatible API key (optional — the app starts without one; `/api/query` will return `502` until a key is configured)

## Running locally

1. Start Postgres + Kafka:

   ```bash
   docker compose up -d
   ```

2. (Optional) export your API key:

   ```bash
   export OPENAI_API_KEY=sk-...
   ```

3. Run the app:

   ```bash
   ./mvnw spring-boot:run
   ```

4. Swagger UI: http://localhost:8080/swagger-ui.html
   Kafka UI (from docker-compose): http://localhost:8081

## API example

```bash
curl -X POST http://localhost:8080/api/query \
  -H "Content-Type: application/json" \
  -d '{"userId": "user-123", "prompt": "Summarize the theory of relativity in one paragraph"}'
```

```json
{
  "id": 1,
  "response": "...",
  "tokensUsed": 128,
  "createdAt": "2026-07-22T22:00:00Z"
}
```

Validation error (`400`):

```json
{
  "timestamp": "2026-07-22T22:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "details": ["prompt: prompt must not be blank"]
}
```

Upstream LLM failure (`502`):

```json
{
  "timestamp": "2026-07-22T22:00:00Z",
  "status": 502,
  "error": "Bad Gateway",
  "message": "OpenAI API error: 500 INTERNAL_SERVER_ERROR"
}
```

Every request — success or failure — is logged asynchronously to the `ai-query-logs` Kafka topic with a `QueryLogEvent` payload (timestamp, userId, prompt length, status, tokens used, model). Watch it via Kafka UI or:

```bash
docker exec -it ai-microservice-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic ai-query-logs --from-beginning
```

## Tests & coverage

```bash
./mvnw test      # run the test suite
./mvnw verify     # run tests + enforce the 90% JaCoCo coverage gate
```

Coverage report: `target/site/jacoco/index.html`.

## Building the container image

```bash
docker build -t ai-spring-microservice:latest .
docker run --rm -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/ai_microservice \
  -e KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9092 \
  -e OPENAI_API_KEY=sk-... \
  ai-spring-microservice:latest
```

The image is a multi-stage build (Eclipse Temurin 21 JDK to build, JRE to run), runs as a non-root user, and exposes a Docker `HEALTHCHECK` against `/actuator/health/liveness`.

## Deploying to Minikube / Kind

1. Build the image and load it into the cluster (skip the push to a registry for local dev):

   ```bash
   docker build -t ai-spring-microservice:latest .
   minikube image load ai-spring-microservice:latest      # Minikube
   # or: kind load docker-image ai-spring-microservice:latest   # Kind
   ```

2. Provide real secret values (don't edit `k8s/secret.yaml` directly with real credentials):

   ```bash
   kubectl create secret generic ai-spring-microservice-secret \
     --from-literal=DB_PASSWORD=postgres \
     --from-literal=OPENAI_API_KEY=sk-... \
     --dry-run=client -o yaml | kubectl apply -f -
   ```

3. Apply the rest of the manifests:

   ```bash
   kubectl apply -f k8s/configmap.yaml
   kubectl apply -f k8s/deployment.yaml
   kubectl apply -f k8s/service.yaml
   kubectl apply -f k8s/hpa.yaml   # requires: minikube addons enable metrics-server
   ```

4. Verify:

   ```bash
   kubectl get pods -l app=ai-spring-microservice
   kubectl port-forward svc/ai-spring-microservice 8080:80
   ```

`k8s/configmap.yaml` points `DB_URL`/`KAFKA_BOOTSTRAP_SERVERS` at in-cluster service names (`postgres:5432`, `kafka:9092`) — for a local cluster without Postgres/Kafka also deployed in-cluster, either deploy them there too, or point the ConfigMap at your host machine's `docker-compose` stack (e.g. via `host.minikube.internal`).

## Project structure

```
src/main/java/com/shreyabhat/ai_spring_microservice/
├── client/        OpenAiClient (WebClient + retry/backoff)
├── config/        WebClient, Kafka topic, OpenAPI beans
├── controller/     QueryController (POST /api/query)
├── dto/           Request/response records
├── entity/        QueryEntity (JPA)
├── exception/      Global exception handling
├── kafka/         Async Kafka producer + event payload
├── repository/     Spring Data JPA repository
└── service/       QueryService (orchestration)
```

## Known limitations / next steps

- `spring.jpa.hibernate.ddl-auto=update` is used for schema management; a production setup would use Flyway/Liquibase migrations instead.
- No authentication/authorization on `/api/query` — add one before exposing this outside a trusted network.
- The Kubernetes manifests deploy the app only; Postgres/Kafka are assumed to be reachable (either in-cluster or via your local `docker-compose` stack).
