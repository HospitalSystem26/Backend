#!/bin/bash
# ============================================================
# eks-deploy.sh
# Applies all k8s-eks manifests to a live EKS cluster in the
# correct dependency order.
#
# Prerequisites:
#   - kubectl configured with your EKS cluster context
#     (aws eks update-kubeconfig --name hospital-system --region us-east-1)
#   - All ECR images already pushed (run build-and-push-ecr.sh first)
#   - Secrets in all-in-one.yaml files filled with real values
#     (replace all REPLACE_WITH_* placeholders)
#
# Usage:
#   bash deploy/scripts/eks-deploy.sh
# ============================================================

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
EKS_DIR="${SCRIPT_DIR}/../k8s-eks"

echo "🚀 Deploying Hospital System to EKS..."
echo "   Cluster: $(kubectl config current-context)"
echo ""

# ── 1. Namespace (must exist before everything else) ──────────
echo "📁 [1/16] Applying namespace..."
kubectl apply -f "${EKS_DIR}/00-namespace.yaml"

# ── 2. Shared JWT Secret (must exist before any service) ──────
echo "🔑 [2/16] Applying shared JWT secret..."
kubectl apply -f "${EKS_DIR}/01-shared-jwt-secret.yaml"

# ── 3. Redis (must exist before doctor-service + appointment-service start) ─
echo "📦 [3/16] Deploying Redis..."
kubectl apply -f "${EKS_DIR}/02b-redis/"
echo "   Waiting for Redis to be ready..."
kubectl rollout status deployment/redis -n hospital-system --timeout=90s

# ── 4. Kafka (must exist before appointment/billing/notification) ────────
echo "📨 [4/16] Deploying Kafka..."
kubectl apply -f "${EKS_DIR}/02-kafka/"
echo "   Waiting for Kafka to be ready..."
kubectl rollout status deployment/kafka -n hospital-system --timeout=120s

# ── 5. Authentication Service ────────────────────────────────────
echo "🔐 [5/16] Deploying authentication-service..."
kubectl apply -f "${EKS_DIR}/03-authentication/"
kubectl rollout status deployment/authentication-service -n hospital-system --timeout=180s

# ── 6. Patient Service ─────────────────────────────────────────
echo "🏥 [6/16] Deploying patient-service..."
kubectl apply -f "${EKS_DIR}/04-patient/"
kubectl rollout status deployment/patient-service -n hospital-system --timeout=180s

# ── 7. Doctor Service ───────────────────────────────────────────
echo "👨‍⚕️ [7/16] Deploying doctor-service..."
kubectl apply -f "${EKS_DIR}/05-doctor/"
kubectl rollout status deployment/doctor-service -n hospital-system --timeout=180s

# ── 8. Pharmacy Service ─────────────────────────────────────────
echo "💊 [8/16] Deploying pharmacy-service..."
kubectl apply -f "${EKS_DIR}/06-pharmacy/"
kubectl rollout status deployment/pharmacy-service -n hospital-system --timeout=180s

# ── 9. Laboratory Service ───────────────────────────────────────
echo "🧪 [9/16] Deploying laboratory-service..."
kubectl apply -f "${EKS_DIR}/07-laboratory/"
kubectl rollout status deployment/laboratory-service -n hospital-system --timeout=180s

# ── 10. Notification Service (needed by appointment) ───────────────────
echo "🔔 [10/16] Deploying notification-service..."
kubectl apply -f "${EKS_DIR}/10-notification/"
kubectl rollout status deployment/notification-service -n hospital-system --timeout=180s

# ── 11. Billing Service (needed by appointment) ───────────────────────
echo "💰 [11/16] Deploying billing-service..."
kubectl apply -f "${EKS_DIR}/09-billing/"
kubectl rollout status deployment/billing-service -n hospital-system --timeout=180s

# ── 12. Appointment Service (depends on doctor, notification, billing, redis) ─
echo "📅 [12/16] Deploying appointment-service..."
kubectl apply -f "${EKS_DIR}/08-appointment/"
kubectl rollout status deployment/appointment-service -n hospital-system --timeout=180s

# ── 13. Admissions Service ─────────────────────────────────────────
echo "🏨 [13/16] Deploying admissions-service..."
kubectl apply -f "${EKS_DIR}/11-admissions/"
kubectl rollout status deployment/admissions-service -n hospital-system --timeout=180s

# ── 14. Inventory Service ──────────────────────────────────────────
echo "📦 [14/16] Deploying inventory-service..."
kubectl apply -f "${EKS_DIR}/12-inventory/"
kubectl rollout status deployment/inventory-service -n hospital-system --timeout=180s

# ── 15. Frontend ───────────────────────────────────────────────────
echo "🌐 [15/16] Deploying frontend..."
kubectl apply -f "${EKS_DIR}/13-frontend/"
kubectl rollout status deployment/frontend -n hospital-system --timeout=180s

# ── 16. Ingress (must be last — all services must exist first) ────────────
echo "🔀 [16/16] Applying Ingress (AWS ALB)..."
kubectl apply -f "${EKS_DIR}/14-ingress/"
echo "   Waiting for ALB to provision (this can take 2-3 minutes)..."
sleep 30
ALB_URL=$(kubectl get ingress hospital-ingress -n hospital-system -o jsonpath='{.status.loadBalancer.ingress[0].hostname}' 2>/dev/null || echo "still provisioning")
echo ""
echo "  🌐 ALB URL: ${ALB_URL}"

# ── Summary ─────────────────────────────────────────────────────
echo ""
echo "════════════════════════════════════════════════"
echo "  ✅ All services deployed!"
echo ""
kubectl get pods -n hospital-system
echo ""
echo "  To check service endpoints:"
echo "  kubectl get svc -n hospital-system"
echo ""
echo "  To watch pod status:"
echo "  kubectl get pods -n hospital-system -w"
echo "════════════════════════════════════════════════"
