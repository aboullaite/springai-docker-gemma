# docker-ai

Customer Support Reply Assistant built with Spring Boot 3.5, Spring AI, and Docker Model Runner or a hosted OpenAI-compatible provider.

## Prerequisites
- Docker Desktop with Model Runner support (Compose launches the model-runner service for you):
  ```bash
  docker desktop enable model-runner --tcp 12434
  docker model pull ai/gemma3-qat:27B-UD-Q4_K_XL
  ```
  The `docker model pull` command keeps the `ai/gemma3-qat:27B-UD-Q4_K_XL` model available locally so the Compose-managed model runner can serve it without reaching out to a remote registry during demos.

## Build
```bash
mvn -q -DskipTests package
```

## Container Image
```bash
docker buildx build -t docker-ai:local .
```
The Compose definition references this local image tag and sets `pull_policy: never`, so Docker Compose will reuse your freshly built image without attempting to pull from a registry.

## Run Locally Against Docker Model Runner
```bash
docker compose up -d
```
This brings up both the `model-runner` service (serving Gemma on port 12434) and the Spring Boot app wired to it. You can confirm the model runner is healthy at http://localhost:12434/v1/models.

Open http://localhost:8080 in a browser for a lightweight UI that posts to the `/ai/draft-reply` endpoint.

## Test the Endpoint
```bash
curl -s -X POST localhost:8080/ai/draft-reply \
  -H 'content-type: application/json' \
  -d '{
    "customerName":"Sara Lindgren",
    "orderId":"SE-48271",
    "subject":"Wrong size received",
    "message":"I ordered size M but got size S. How do I exchange?"
  }' | jq .
```

## Switch to Hosted Provider
```bash
export OPENAI_API_KEY=sk-...
docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=prod -e OPENAI_API_KEY docker-ai:local
```
