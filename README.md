# 🧞 InfraGenie — AI-Powered Cloud-Native IaC Generator

> **Describe your architecture in plain English → Get production-ready Infrastructure-as-Code**

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-green?logo=springboot)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0-blue?logo=spring)](https://docs.spring.io/spring-ai/reference/)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

---

## 🌟 What is InfraGenie?

InfraGenie is an AI-powered tool that converts **natural language architecture descriptions** into **production-ready Infrastructure-as-Code**. Simply describe what you want to build, and InfraGenie generates:

| Output | Description |
|--------|-------------|
| 🏗️ **Terraform** | Complete `.tf` files with provider config, variables, outputs, and security best practices |
| 🐳 **Dockerfile** | Multi-stage, security-hardened Dockerfiles for each service |
| ☸️ **Kubernetes** | Deployments, Services, Ingress, ConfigMaps, NetworkPolicies, HPAs |
| ⎈ **Helm Charts** | Full chart with `values.yaml`, templates, helpers, and NOTES.txt |
| 🐙 **Docker Compose** | Development-ready compose files with health checks and networking |
| 🔒 **Security Scan** | AI-powered security analysis of generated IaC |
| 📊 **Architecture Diagram** | Auto-generated Mermaid.js diagrams |

---

## 🏛️ Architecture

```
┌─────────────────────────────────────────────────────┐
│                    InfraGenie                         │
│                                                       │
│  ┌─────────┐    ┌──────────────┐    ┌──────────────┐ │
│  │ Web UI  │───▶│  REST API    │───▶│ Orchestrator │ │
│  │(Thymeleaf)│  │ Controller   │    │              │ │
│  └─────────┘    └──────────────┘    └──────┬───────┘ │
│                                            │         │
│                    ┌───────────────────────┐│         │
│                    ▼                       ▼│         │
│  ┌──────────────────────┐  ┌──────────────────────┐  │
│  │  Blueprint Parser    │  │   IaC Generators     │  │
│  │  (NL → Blueprint)    │  │  ┌─ Terraform       │  │
│  │       [AI]           │  │  ├─ Dockerfile       │  │
│  └──────────────────────┘  │  ├─ Kubernetes       │  │
│                            │  ├─ Helm Chart       │  │
│  ┌──────────────────────┐  │  └─ Docker Compose   │  │
│  │  Security Scanner    │  └──────────────────────┘  │
│  │  (Rule + AI based)   │                            │
│  └──────────────────────┘  ┌──────────────────────┐  │
│                            │  Diagram Service     │  │
│  ┌──────────────────────┐  │  (Mermaid + Summary) │  │
│  │  OpenAI / GPT-4o     │  └──────────────────────┘  │
│  │  (via Spring AI)     │                            │
│  └──────────────────────┘                            │
└─────────────────────────────────────────────────────┘
```

---

## 🚀 Quick Start

### Prerequisites

- Java 21+
- Maven 3.9+
- An OpenAI API key (GPT-4o recommended)

### 1. Clone & Configure

```bash
git clone https://github.com/your-org/infra-genie.git
cd infra-genie

# Set your OpenAI API key
export OPENAI_API_KEY=sk-your-key-here
```

### 2. Build & Run

```bash
mvn clean package -DskipTests
java -jar target/infra-genie-1.0.0-SNAPSHOT.jar
```

### 3. Open the UI

Visit **http://localhost:8080** — describe your architecture and click **Generate IaC**!

### 4. Or use the API directly

```bash
curl -X POST http://localhost:8080/api/v1/generate \
  -H "Content-Type: application/json" \
  -d '{
    "description": "A Spring Boot REST API with PostgreSQL database and Redis cache on AWS. The API should be publicly accessible through a load balancer. Include monitoring with Prometheus.",
    "cloudProvider": "aws",
    "environment": "production",
    "outputFormats": ["terraform", "dockerfile", "kubernetes", "docker-compose"],
    "enableSecurityScan": true
  }'
```

---

## 📡 API Reference

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/v1/generate` | POST | Generate IaC from natural language |
| `/api/v1/providers` | GET | List supported cloud providers |
| `/api/v1/formats` | GET | List supported output formats |
| `/api/v1/health` | GET | Health check |
| `/swagger-ui.html` | GET | Interactive API documentation |

---

## 🐳 Run with Docker

```bash
# Build the image
docker build -f docker/Dockerfile -t infragenie:latest .

# Run
docker run -p 8080:8080 \
  -e OPENAI_API_KEY=sk-your-key-here \
  infragenie:latest
```

---

## ☸️ Deploy to Kubernetes

```bash
# Create namespace and deploy
kubectl apply -f k8s/namespace.yaml

# Create the secret with your API key
kubectl create secret generic infragenie-secrets \
  --from-literal=openai-api-key=sk-your-key-here \
  -n infragenie

# Deploy the application
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/ingress.yaml

# Check status
kubectl get pods -n infragenie
```

---

## 📁 Project Structure

```
infra-genie/
├── src/main/java/com/infragenie/
│   ├── InfraGenieApplication.java          # Spring Boot entry point
│   ├── config/
│   │   ├── InfraGenieProperties.java       # App configuration
│   │   └── OpenApiConfig.java              # Swagger config
│   ├── controller/
│   │   ├── InfraGenieController.java       # REST API
│   │   └── WebController.java              # Web UI controller
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java     # Error handling
│   │   ├── IaCGenerationException.java
│   │   └── UnsupportedProviderException.java
│   ├── model/
│   │   ├── ArchitectureBlueprint.java      # Structured arch representation
│   │   ├── InfraRequest.java               # API request
│   │   ├── InfraResponse.java              # API response
│   │   └── SecurityFinding.java            # Security scan result
│   └── service/
│       ├── BlueprintParserService.java     # NL → Blueprint (AI)
│       ├── DiagramService.java             # Mermaid diagrams (AI)
│       ├── InfraGenieOrchestrator.java     # Main pipeline orchestrator
│       ├── SecurityScannerService.java     # Security scanning (Rule + AI)
│       └── generators/
│           ├── IaCGenerator.java           # Strategy interface
│           ├── TerraformGenerator.java     # Terraform .tf files
│           ├── DockerfileGenerator.java    # Multi-stage Dockerfiles
│           ├── KubernetesGenerator.java    # K8s manifests
│           ├── HelmChartGenerator.java     # Helm charts
│           └── DockerComposeGenerator.java # docker-compose.yml
├── src/main/resources/
│   ├── application.yml                     # Configuration
│   └── templates/index.html                # Web UI
├── src/test/java/com/infragenie/
│   ├── controller/InfraGenieControllerTest.java
│   └── service/InfraGenieOrchestratorTest.java
├── docker/
│   ├── Dockerfile                          # Multi-stage Docker build
│   └── .dockerignore
├── k8s/
│   ├── namespace.yaml
│   ├── deployment.yaml                     # K8s deployment + service + secret
│   └── ingress.yaml
├── .github/workflows/
│   └── ci-cd.yml                           # GitHub Actions CI/CD pipeline
├── pom.xml                                 # Maven build
└── README.md                               # This file
```

---

## 🔧 Configuration

| Property | Default | Description |
|----------|---------|-------------|
| `OPENAI_API_KEY` | - | Your OpenAI API key |
| `spring.ai.openai.chat.options.model` | `gpt-4o` | AI model to use |
| `spring.ai.openai.chat.options.temperature` | `0.3` | Creativity level (lower = more deterministic) |
| `infragenie.supported-providers` | `aws, azure, gcp` | Supported cloud providers |
| `infragenie.security.enforce-best-practices` | `true` | Enable security enforcement |

---

## 🛣️ Roadmap

- [ ] **Ollama/Local LLM Support** — Run without OpenAI using local models
- [ ] **Pulumi Generator** — TypeScript/Python IaC output
- [ ] **Cost Estimation** — Estimate monthly cloud costs
- [ ] **Git Integration** — Auto-create PRs with generated IaC
- [ ] **Template Library** — Pre-built architecture templates
- [ ] **Multi-cloud** — Generate IaC for multiple providers at once
- [ ] **Diff Mode** — Show changes when re-generating
- [ ] **Plugin System** — Custom generators via SPI

---

## 🤝 Contributing

1. Fork the repo
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

<p align="center">
  Built with ❤️ using Spring Boot, Spring AI, and GPT-4o<br>
  <strong>🧞 Your wish is my command.</strong>
</p>

