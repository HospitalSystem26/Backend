#!/bin/bash
# ============================================================
# build-and-push-ecr.sh
# Builds all 10 hospital microservice Docker images and pushes
# them to AWS ECR.
#
# Prerequisites:
#   - AWS CLI installed and configured (aws configure)
#   - Docker installed and running
#   - ECR repositories already created for each service
#
# Usage:
#   export AWS_ACCOUNT_ID=123456789012
#   export AWS_REGION=us-east-1
#   bash deploy/scripts/build-and-push-ecr.sh
# ============================================================

set -e  # Exit immediately on error

# ── Configuration ─────────────────────────────────────────────
AWS_ACCOUNT_ID="${AWS_ACCOUNT_ID:?ERROR: Set AWS_ACCOUNT_ID env var}"
AWS_REGION="${AWS_REGION:-us-east-1}"
ECR_BASE="${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com"
IMAGE_TAG="${IMAGE_TAG:-latest}"

# Backend services (built from Backend1/ repo)
BACKEND_SERVICES=(
  "authentication-service"
  "pharmacy-service"
  "laboratory-service"
  "patient-service"
  "doctor-service"
  "appointment-service"
  "billing-service"
  "notification-service"
  "admissions-service"
  "inventory-service"
)

# Frontend repo path (relative to Backend1/)
FRONTEND_DIR="$(dirname "$0")/../../Frontend"

# Note: Redis uses the public confluentinc/cp-kafka image — no ECR push needed.

# ── Login to ECR ──────────────────────────────────────────────
echo "🔐 Logging into ECR..."
aws ecr get-login-password --region "${AWS_REGION}" | \
  docker login --username AWS --password-stdin "${ECR_BASE}"

# ── Build & Push each backend service ────────────────────────────
for SERVICE in "${BACKEND_SERVICES[@]}"; do
  ECR_IMAGE="${ECR_BASE}/hospital/${SERVICE}:${IMAGE_TAG}"
  SERVICE_DIR="$(dirname "$0")/../../${SERVICE}"

  echo ""
  echo "══════════════════════════════════════════"
  echo "  Building: ${SERVICE}"
  echo "  Image:    ${ECR_IMAGE}"
  echo "══════════════════════════════════════════"

  # Create ECR repository if it doesn't exist
  aws ecr describe-repositories --repository-names "hospital/${SERVICE}" \
    --region "${AWS_REGION}" > /dev/null 2>&1 || \
    aws ecr create-repository \
      --repository-name "hospital/${SERVICE}" \
      --region "${AWS_REGION}" \
      --image-scanning-configuration scanOnPush=true \
      --image-tag-mutability MUTABLE

  # Build the Docker image
  docker build \
    --platform linux/amd64 \
    -t "${ECR_IMAGE}" \
    "${SERVICE_DIR}"

  # Push to ECR
  docker push "${ECR_IMAGE}"

  echo "  ✅ Pushed: ${ECR_IMAGE}"
done

# ── Build & Push frontend ─────────────────────────────────────
echo ""
echo "══════════════════════════════════════════"
echo "  Building: frontend"
echo "══════════════════════════════════════════"

FRONTEND_ECR_IMAGE="${ECR_BASE}/hospital/frontend:${IMAGE_TAG}"

if [ -z "${ALB_URL:-}" ]; then
  echo "  ⚠️  ALB_URL not set — building frontend without API base URL."
  echo "     Set ALB_URL env var to embed the ALB URL in the React bundle:"
  echo "     export ALB_URL=http://xxxxx.us-east-1.elb.amazonaws.com"
fi

aws ecr describe-repositories --repository-names "hospital/frontend" \
  --region "${AWS_REGION}" > /dev/null 2>&1 || \
  aws ecr create-repository \
    --repository-name "hospital/frontend" \
    --region "${AWS_REGION}" \
    --image-scanning-configuration scanOnPush=true

docker build \
  --platform linux/amd64 \
  --build-arg VITE_API_BASE_URL="${ALB_URL:-}" \
  -t "${FRONTEND_ECR_IMAGE}" \
  "${FRONTEND_DIR}"

docker push "${FRONTEND_ECR_IMAGE}"
echo "  ✅ Pushed: ${FRONTEND_ECR_IMAGE}"

echo ""
echo "════════════════════════════════════════════════"
echo "  ✅ All images pushed to ECR successfully!"
echo ""
echo "  Next steps:"
echo "  1. Replace <ACCOUNT_ID> in k8s-eks/ with: ${AWS_ACCOUNT_ID}"
echo "  2. Replace <REGION> in k8s-eks/ with:     ${AWS_REGION}"
echo "  3. Run: bash deploy/scripts/eks-deploy.sh"
echo "════════════════════════════════════════════════"
