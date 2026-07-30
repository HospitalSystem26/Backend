#!/bin/bash
# ============================================================
# build-and-push-dockerhub.sh
# Builds all 11 hospital images (10 backend + frontend) and
# pushes them to Docker Hub under fave123/.
#
# Prerequisites:
#   - Docker installed and running
#   - Docker Hub account: fave123
#   - Logged in to Docker Hub: docker login
#
# Usage:
#   bash deploy/scripts/build-and-push-dockerhub.sh
#
# Optional — embed ALB URL in the frontend bundle:
#   export ALB_URL=http://xxxxx.us-east-1.elb.amazonaws.com
#   bash deploy/scripts/build-and-push-dockerhub.sh
# ============================================================

set -e

DOCKERHUB_USER="fave123"
IMAGE_TAG="${IMAGE_TAG:-latest}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"
FRONTEND_DIR="$(cd "${SCRIPT_DIR}/../../../Frontend" && pwd)"

# ── Backend services ───────────────────────────────────────────
SERVICES=(
  # "authentication-service"  # Already pushed to Docker Hub
  # "pharmacy-service"        # Already pushed to Docker Hub
  # "laboratory-service"      # Already pushed to Docker Hub
  # "patient-service"
  # "doctor-service"
  # "appointment-service"
  # "billing-service"
  "notification-service"
  "admissions-service"  
  "inventory-service"
)

echo ""
echo "════════════════════════════════════════════════════════"
echo "  Building & Pushing remaining images to Docker Hub"
echo "  User: ${DOCKERHUB_USER}"
echo "════════════════════════════════════════════════════════"

# ── Build & Push each backend service ─────────────────────────
for SERVICE in "${SERVICES[@]}"; do
  IMAGE="${DOCKERHUB_USER}/hospital-${SERVICE}:${IMAGE_TAG}"
  SERVICE_DIR="${BACKEND_ROOT}/${SERVICE}"

  echo ""
  echo "──────────────────────────────────────────────────────"
  echo "  📦 Building: ${SERVICE}"
  echo "  🏷  Image:   ${IMAGE}"
  echo "──────────────────────────────────────────────────────"

  docker build \
    --platform linux/amd64 \
    -t "${IMAGE}" \
    "${SERVICE_DIR}"

  docker push "${IMAGE}"
  echo "  ✅ Pushed: ${IMAGE}"
done

# ── Build & Push frontend ──────────────────────────────────────
echo ""
echo "──────────────────────────────────────────────────────"
echo "  🌐 Building: frontend"
echo "──────────────────────────────────────────────────────"

FRONTEND_IMAGE="${DOCKERHUB_USER}/hospital-frontend:${IMAGE_TAG}"

if [ -z "${ALB_URL:-}" ]; then
  echo "  ⚠️  ALB_URL not set — building without API base URL."
  echo "     (Set it after your EKS cluster is up and rebuild)"
  echo "     export ALB_URL=http://xxxxx.us-east-1.elb.amazonaws.com"
fi

docker build \
  --platform linux/amd64 \
  --build-arg VITE_API_BASE_URL="${ALB_URL:-}" \
  -t "${FRONTEND_IMAGE}" \
  "${FRONTEND_DIR}"

docker push "${FRONTEND_IMAGE}"
echo "  ✅ Pushed: ${FRONTEND_IMAGE}"

# ── Summary ────────────────────────────────────────────────────
echo ""
echo "════════════════════════════════════════════════════════"
echo "  ✅ All 11 images pushed to Docker Hub!"
echo ""
echo "  View your images at:"
echo "  https://hub.docker.com/u/${DOCKERHUB_USER}"
echo ""
echo "  Next steps:"
echo "  1. Get AWS access (for EKS cluster only)"
echo "  2. Run: bash deploy/scripts/eks-deploy.sh"
echo "  3. Get ALB URL, rebuild frontend with ALB_URL set"
echo "════════════════════════════════════════════════════════"
