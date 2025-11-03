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

## Deploy to Google Cloud Run

The `deploy-cloudrun.sh` script automates deployment to Google Cloud Run with the following features:
- Builds Docker image for `linux/amd64` platform (required by Cloud Run)
- Stores OpenAI API key securely in Google Secret Manager
- Grants necessary permissions to Cloud Run service account
- Pushes image to Google Container Registry with versioned and latest tags
- Deploys to Cloud Run with production profile

### Prerequisites
- [Google Cloud SDK](https://cloud.google.com/sdk/docs/install) installed and authenticated
- A Google Cloud project with billing enabled
- Docker running locally

### Deployment Steps

1. Set required environment variables:
```bash
export GCP_PROJECT_ID="your-gcp-project-id"
export OPENAI_API_KEY="your-openai-api-key"
```

2. Optional: Customize deployment settings:
```bash
export GCP_REGION="us-central1"        # default
export SERVICE_NAME="docker-ai"        # default
export IMAGE_TAG="v1.0.0"              # default: timestamp
```

3. Run the deployment script:
```bash
./deploy-cloudrun.sh
```

The script will:
- Enable required GCP APIs (Cloud Run, Container Registry, Secret Manager)
- Create/update the OpenAI API key secret
- Build and push the Docker image
- Deploy to Cloud Run with the `prod` profile
- Output the service URL

### Testing the Deployed Service

Once deployed, test the endpoint:
```bash
SERVICE_URL=$(gcloud run services describe docker-ai \
  --platform managed \
  --region us-central1 \
  --format 'value(status.url)')

curl -s -X POST ${SERVICE_URL}/ai/draft-reply \
  -H 'content-type: application/json' \
  -d '{
    "customerName":"Sara Lindgren",
    "orderId":"SE-48271",
    "subject":"Wrong size received",
    "message":"I ordered size M but got size S. How do I exchange?"
  }' | jq .
```
