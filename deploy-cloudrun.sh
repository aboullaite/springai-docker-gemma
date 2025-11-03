#!/bin/bash

# Google Cloud Run Deployment Script for docker-ai

set -e

# Configuration variables
PROJECT_ID="${GCP_PROJECT_ID:-your-project-id}"
REGION="${GCP_REGION:-us-central1}"
SERVICE_NAME="${SERVICE_NAME:-docker-ai}"
IMAGE_TAG="${IMAGE_TAG:-$(date +%Y%m%d-%H%M%S)}"
IMAGE_NAME="gcr.io/${PROJECT_ID}/${SERVICE_NAME}:${IMAGE_TAG}"
IMAGE_LATEST="gcr.io/${PROJECT_ID}/${SERVICE_NAME}:latest"
SECRET_NAME="${SECRET_NAME:-openai-api-key}"

# Check if gcloud is installed
if ! command -v gcloud &> /dev/null; then
    echo "Error: gcloud CLI is not installed. Please install it from https://cloud.google.com/sdk/docs/install"
    exit 1
fi

# Check for OPENAI_API_KEY
if [ -z "${OPENAI_API_KEY}" ]; then
    echo "Error: OPENAI_API_KEY environment variable is not set."
    echo "Please set it with: export OPENAI_API_KEY='your-api-key'"
    exit 1
fi

# Print configuration
echo "===== Deployment Configuration ====="
echo "Project ID: ${PROJECT_ID}"
echo "Region: ${REGION}"
echo "Service Name: ${SERVICE_NAME}"
echo "Image: ${IMAGE_NAME}"
echo "===================================="
echo ""

# Prompt for confirmation
read -p "Do you want to continue with this deployment? (y/n) " -n 1 -r
echo
if [[ ! $REPLY =~ ^[Yy]$ ]]; then
    echo "Deployment cancelled."
    exit 1
fi

# Set the project
echo "Setting GCP project to ${PROJECT_ID}..."
gcloud config set project "${PROJECT_ID}"

# Enable required APIs
echo "Enabling required GCP APIs..."
gcloud services enable run.googleapis.com
gcloud services enable containerregistry.googleapis.com
gcloud services enable secretmanager.googleapis.com

# Get the Cloud Run service account
COMPUTE_SA="${PROJECT_ID%%[a-z-]*}$(echo ${PROJECT_ID} | grep -o '[0-9]*')-compute@developer.gserviceaccount.com"
if [ -z "$(echo ${PROJECT_ID} | grep -o '[0-9]*')" ]; then
    # If project ID doesn't contain numbers, get the project number
    PROJECT_NUMBER=$(gcloud projects describe "${PROJECT_ID}" --format='value(projectNumber)')
    COMPUTE_SA="${PROJECT_NUMBER}-compute@developer.gserviceaccount.com"
fi

# Create or update the secret
echo "Creating/updating secret in Secret Manager..."
if gcloud secrets describe "${SECRET_NAME}" --project="${PROJECT_ID}" &> /dev/null; then
    echo "Secret ${SECRET_NAME} already exists. Adding new version..."
    echo -n "${OPENAI_API_KEY}" | gcloud secrets versions add "${SECRET_NAME}" --data-file=-
else
    echo "Creating new secret ${SECRET_NAME}..."
    echo -n "${OPENAI_API_KEY}" | gcloud secrets create "${SECRET_NAME}" --data-file=-
fi

# Grant Cloud Run service account access to the secret
echo "Granting Secret Manager access to Cloud Run service account ${COMPUTE_SA}..."
gcloud secrets add-iam-policy-binding "${SECRET_NAME}" \
    --member="serviceAccount:${COMPUTE_SA}" \
    --role="roles/secretmanager.secretAccessor" \
    --project="${PROJECT_ID}"

# Configure Docker to use gcloud as credential helper
echo "Configuring Docker authentication..."
gcloud auth configure-docker

# Build the image for linux/amd64 platform (required by Cloud Run)
echo "Building Docker image for linux/amd64 platform..."
docker build --platform linux/amd64 -t "${IMAGE_NAME}" -t "${IMAGE_LATEST}" .

echo "Pushing versioned image to Google Container Registry..."
docker push "${IMAGE_NAME}"

echo "Pushing latest tag to Google Container Registry..."
docker push "${IMAGE_LATEST}"

# Deploy to Cloud Run
echo "Deploying to Cloud Run..."
gcloud run deploy "${SERVICE_NAME}" \
  --image "${IMAGE_NAME}" \
  --platform managed \
  --region "${REGION}" \
  --allow-unauthenticated \
  --set-env-vars "SPRING_PROFILES_ACTIVE=prod" \
  --set-secrets "OPENAI_API_KEY=${SECRET_NAME}:latest" \
  --memory 512Mi \
  --cpu 1 \
  --min-instances 0 \
  --max-instances 10 \
  --timeout 300 \
  --port 8080

# Get the service URL
SERVICE_URL=$(gcloud run services describe "${SERVICE_NAME}" \
  --platform managed \
  --region "${REGION}" \
  --format 'value(status.url)')

echo ""
echo "===== Deployment Complete ====="
echo "Service URL: ${SERVICE_URL}"
echo "Health check: ${SERVICE_URL}/actuator/health"
echo "==============================="