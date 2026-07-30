# 🏥 Hospital System — Deploy Folder

This folder contains **all deployment configuration** for the Hospital System microservices platform.

## 📁 Folder Structure

```
deploy/
├── docker/                  # All Dockerfiles (copied from each service)
│   ├── authentication-service.Dockerfile
│   ├── pharmacy-service.Dockerfile
│   ├── laboratory-service.Dockerfile
│   ├── patient-service.Dockerfile
│   ├── doctor-service.Dockerfile
│   ├── appointment-service.Dockerfile
│   ├── billing-service.Dockerfile
│   ├── notification-service.Dockerfile
│   ├── admissions-service.Dockerfile
│   ├── inventory-service.Dockerfile
│   └── frontend.Dockerfile           ← Needs to be created
│
├── k8s-local/               # Minikube / local K8s manifests (imagePullPolicy: Never)
│   ├── 00-namespace.yaml
│   ├── 01-shared-jwt-secret.yaml
│   ├── 02-kafka/
│   │   ├── deployment.yaml
│   │   └── service.yaml
│   ├── 03-authentication/
│   ├── 04-patient/
│   ├── 05-doctor/
│   ├── 06-pharmacy/
│   ├── 07-laboratory/
│   ├── 08-appointment/
│   ├── 09-billing/
│   ├── 10-notification/
│   ├── 11-admissions/
│   └── 12-inventory/
│
├── k8s-eks/                 # ⭐ AWS EKS manifests (imagePullPolicy: IfNotPresent, ECR image URLs)
│   ├── 00-namespace.yaml
│   ├── 01-shared-jwt-secret.yaml
│   ├── 02-kafka/
│   │   ├── deployment.yaml
│   │   └── service.yaml
│   ├── 03-authentication/
│   ├── 04-patient/
│   ├── 05-doctor/
│   ├── 06-pharmacy/
│   ├── 07-laboratory/
│   ├── 08-appointment/
│   ├── 09-billing/
│   ├── 10-notification/
│   ├── 11-admissions/
│   └── 12-inventory/
│       ├── deployment.yaml
│       ├── service.yaml     ← (where applicable)
│       └── secret.yaml      ← (where applicable)
│
├── docker-compose.yml       # Local full-stack dev environment
└── scripts/
    ├── build-and-push-ecr.sh      # Script to build & push all images to ECR
    └── eks-deploy.sh              # Script to apply all k8s-eks manifests in order
```

## 🚀 Deployment Paths

### 1. Local Development (docker-compose)
```bash
cp .env.example .env   # fill in real credentials
docker-compose up --build
```

### 2. Local Kubernetes (Minikube)
```bash
minikube start --cpus=6 --memory=8000
eval $(minikube docker-env)   # point Docker to Minikube's daemon

# Build all images inside Minikube
docker build -t hospital/authentication-service:latest ./authentication-service
# ... repeat for each service

kubectl apply -f deploy/k8s-local/00-namespace.yaml
kubectl apply -f deploy/k8s-local/01-shared-jwt-secret.yaml
kubectl apply -f deploy/k8s-local/02-kafka/
kubectl apply -f deploy/k8s-local/03-authentication/
# ... apply remaining services in order
```

### 3. AWS EKS — ⭐ Primary Target

#### Prerequisites
- AWS CLI configured (`aws configure`)
- `eksctl` installed
- ECR repositories created per service
- Docker images built & pushed to ECR

#### Steps
```bash
# 1. Create EKS cluster (one-time, costs money)
eksctl create cluster \
  --name hospital-system \
  --region us-east-1 \
  --nodegroup-name standard-workers \
  --node-type t3.medium \
  --nodes 3 \
  --nodes-min 2 \
  --nodes-max 5

# 2. Authenticate with ECR
aws ecr get-login-password --region us-east-1 | \
  docker login --username AWS --password-stdin <ACCOUNT_ID>.dkr.ecr.us-east-1.amazonaws.com

# 3. Build & push all images
bash deploy/scripts/build-and-push-ecr.sh

# 4. Deploy to EKS (update ECR_BASE in script first)
bash deploy/scripts/eks-deploy.sh
```

## ⚠️ Critical Notes

1. **JWT_SECRET** must be identical across ALL services. It's in `01-shared-jwt-secret.yaml` — only one place.
2. **`imagePullPolicy: Never`** is for Minikube ONLY. EKS manifests use `IfNotPresent`.
3. **Image names** in k8s-eks use full ECR URLs: `<ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com/hospital/<service>:latest`
4. **Secrets with placeholder values** (groq-api-key, cloudinary, etc.) must be filled before deploying.
5. **pharmacy-service Dockerfile** is missing the non-root user — flagged for fix.

## 📊 Service Port Map

| Service               | Internal Port | Exposed Port (dev) |
|-----------------------|---------------|--------------------|
| authentication-service| 8080          | 8081               |
| pharmacy-service      | 8080          | 8082               |
| laboratory-service    | 8080          | 8083               |
| patient-service       | 8080          | 8084               |
| doctor-service        | 8080          | 8085               |
| appointment-service   | 8080          | 8086               |
| billing-service       | 8080          | 8087               |
| notification-service  | 8080          | 8088               |
| admissions-service    | 8080          | 8089               |
| inventory-service     | 8080          | 8090               |
| kafka                 | 9092/9093     | 9092               |
