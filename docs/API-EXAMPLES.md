# InfraGenie - API Usage Examples
# ================================

## Example 1: Simple Spring Boot API on AWS
```bash
curl -X POST http://localhost:8080/api/v1/generate \
  -H "Content-Type: application/json" \
  -d '{
    "description": "A Spring Boot REST API with PostgreSQL database on AWS. The API should be publicly accessible through a load balancer.",
    "cloudProvider": "aws",
    "environment": "dev",
    "outputFormats": ["terraform", "dockerfile", "kubernetes"],
    "enableSecurityScan": true
  }'
```

## Example 2: Full Microservices Architecture on AWS
```bash
curl -X POST http://localhost:8080/api/v1/generate \
  -H "Content-Type: application/json" \
  -d '{
    "description": "I need a microservices architecture on AWS with: 1) An API Gateway built with Spring Boot that handles authentication and routing, 2) A User Service with PostgreSQL for user management, 3) An Order Service with MongoDB for order processing, 4) Redis for distributed caching, 5) RabbitMQ for async messaging between services, 6) An S3 bucket for file uploads. The API Gateway should be publicly accessible through an ALB. All services should communicate over a private VPC. Include monitoring with Prometheus and Grafana.",
    "cloudProvider": "aws",
    "environment": "production",
    "outputFormats": ["terraform", "dockerfile", "kubernetes", "helm", "docker-compose"],
    "enableSecurityScan": true
  }'
```

## Example 3: Simple Web App on Azure
```bash
curl -X POST http://localhost:8080/api/v1/generate \
  -H "Content-Type: application/json" \
  -d '{
    "description": "A Node.js web application with a React frontend, Express.js backend API, PostgreSQL database, and Redis for session storage on Azure. The web app should be accessible via HTTPS with a custom domain.",
    "cloudProvider": "azure",
    "environment": "staging",
    "outputFormats": ["terraform", "dockerfile", "docker-compose"],
    "enableSecurityScan": true
  }'
```

## Example 4: ML Pipeline on GCP
```bash
curl -X POST http://localhost:8080/api/v1/generate \
  -H "Content-Type: application/json" \
  -d '{
    "description": "A machine learning pipeline on GCP with: a Python FastAPI model serving endpoint, a data processing worker that reads from Cloud Storage, a PostgreSQL database for metadata, and Redis for model prediction caching. The serving endpoint should autoscale based on CPU usage.",
    "cloudProvider": "gcp",
    "environment": "production",
    "outputFormats": ["terraform", "dockerfile", "kubernetes"],
    "enableSecurityScan": true
  }'
```

## Utility Endpoints

### List supported cloud providers
```bash
curl http://localhost:8080/api/v1/providers
```

### List supported output formats
```bash
curl http://localhost:8080/api/v1/formats
```

### Health check
```bash
curl http://localhost:8080/api/v1/health
```

### Swagger UI
Open in browser: http://localhost:8080/swagger-ui.html

