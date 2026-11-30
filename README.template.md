# Foundation AI Chat Service 🚀

GitHub template demonstrating Spring AI integration on the iQ Key Value platform. Extends the standard `foundation-microservice-project-layout` with a working chat feature backed by Ollama — use it as a starting point for services that need locally-hosted LLM-backed conversational capabilities.

## About

This template provides:

- **Feature-sliced Maven single-module layout** — vertical feature packages (`chat`, `ping`) alongside cross-cutting `infrastructure` and `shared` packages, with MyBatis, PostgreSQL, Liquibase, and RabbitMQ wired up
- **Spring AI integration** — chat endpoint wired to a local Ollama instance by default; the model is selected per request and can be swapped to any OpenAI-compatible provider via `spring.ai.*` config
- **LLM function calling** — exposes `getAvailablePlans` and `getCurrentUserProfile` tool callbacks to the model, backed by the Billing service and JWT claims
- **Prompt-injection guard** — heuristic input rejection, English-only script gate, and an output-side system-prompt leak check (`PromptGuard`), toggleable via config
- **Multi-profile Spring config** — `local`, `sit`, `uat`, `prd` profiles with correct defaults per environment
- **Docker Compose** — `compose.base.yaml` with PostgreSQL, RabbitMQ, DbGate, Ollama, SonarQube, Prometheus, and Grafana; `compose.container.yaml` for the full runtime stack including the service container
- **Dockerfile** — multi-stage build with layered JAR extraction, non-root `appuser`, and JVM tuning
- **Security** — Spring Security + OAuth2 Resource Server (RS256 JWT); JWKS URI in deployed environments, classpath PEM fallback for local/tests
- **Multi-tenancy** — tenant resolved from `X-Tenant-ID` or the JWT `tenant_id` claim; per-tenant schema provisioning via Liquibase
- **Observability** — Micrometer + Prometheus + structured JSON logging (Logstash encoder)
- **Quality tools** — Checkstyle, JaCoCo (60% gate), ArchUnit, Husky git hooks, commitlint

## Template Usage

1. Click **[Use this template](https://github.com/IQKV/foundation-ai-chat-service/generate)** to create your repository
2. Replace all `aichat` / `AiChatService` tokens with your service name (see the token map in `foundation-microservice-project-layout`)
3. Update `pom.xml` — `artifactId`, `name`, `description`, `start-class`
4. Rename the Java package from `com.iqkv.foundation.aichatservice` to your package
5. Adjust or extend the Spring AI chat feature to fit your use case
6. Remove unused dependencies from `pom.xml` (e.g. `spring-ai-starter-model-ollama`, `shedlock-*` if no AI or scheduled jobs are needed)

## Quick Links

- [API Documentation](./docs/api/README.md)
- [Architecture Overview](./docs/architecture/README.md)
- [Deployment Guide](./docs/deployment/README.md)
- [Contributing Guidelines](.github/CONTRIBUTING.md)

## Tech Stack

- Java 25 / Spring Boot 4.x
- Spring AI with Ollama (default; switchable to any OpenAI-compatible provider)
- MyBatis 3.x (no JPA) + PostgreSQL 17
- Liquibase for schema migrations
- RabbitMQ for tenant provisioning events
- Spring Security + OAuth2 Resource Server (RS256 JWT)
- ShedLock for distributed scheduled jobs
- Micrometer + Prometheus
- springdoc-openapi (Swagger UI)
- ArchUnit, Testcontainers, JaCoCo, Checkstyle

## Prerequisites

- JDK 25 (Eclipse Temurin)
- Maven 3.9+
- Node.js >= 22.15.0 & pnpm >= 10.33.2 (git hooks)
- Docker & Docker Compose
- [Ollama](https://ollama.com) running locally with at least one model pulled (e.g. `ollama pull llama3.2`)

## Quick Start

```bash
# Clone or use as template
git clone https://github.com/IQKV/foundation-ai-chat-service.git my-service
cd my-service

# Install git hooks
pnpm install

# Pull a model into Ollama (one-time)
ollama pull llama3.2

# Copy environment variables
cp .env.example .env.local
# Defaults point to Ollama on localhost:11434 — no API key needed for local dev

# Start dependencies (PostgreSQL, RabbitMQ, Ollama, DbGate, etc.)
docker compose up -d

# Run the service with the local profile
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
# → API:      http://localhost:8080
# → Actuator: http://localhost:8081/actuator/health
# → Swagger:  http://localhost:8080/swagger-ui.html
```

## Environment Variables

| Variable                              | Default                             | Description                                                    |
| :------------------------------------ | :---------------------------------- | :------------------------------------------------------------- |
| `DB_HOST`                             | `localhost`                         | PostgreSQL host                                                |
| `DB_PORT`                             | `5432`                              | PostgreSQL port                                                |
| `DB_NAME`                             | `aichatservice`                     | Database name                                                  |
| `DB_USERNAME`                         | `svc_aichat_dba`                    | Database user                                                  |
| `DB_PASSWORD`                         | `svc_aichat_dba`                    | Database password                                              |
| `RABBITMQ_HOST`                       | `localhost`                         | RabbitMQ host                                                  |
| `RABBITMQ_PORT`                       | `5672`                              | RabbitMQ AMQP port                                             |
| `RABBITMQ_USERNAME`                   | `svc_aichat_rmq`                    | RabbitMQ user                                                  |
| `RABBITMQ_PASSWORD`                   | `svc_aichat_rmq`                    | RabbitMQ password                                              |
| `MESSAGING_ENABLED`                   | `false`                             | Enables RabbitMQ listeners (`iqkv.messaging.rabbitmq.enabled`) |
| `SPRING_PROFILES_ACTIVE`              | `local`                             | Active Spring profile                                          |
| `ROLLOUT_MODE`                        | `MULTI_TENANT`                      | Platform rollout mode (`MULTI_TENANT` / `SINGLE_TENANT`)       |
| `JWT_JWKS_URI`                        | (blank)                             | IAM JWKS endpoint; when blank the classpath PEM is used        |
| `JWT_PUBLIC_KEY_PATH`                 | `classpath:keys/public.pem`         | RSA public key PEM used when `JWT_JWKS_URI` is unset           |
| `SPRING_AI_OLLAMA_BASE_URL`           | `http://localhost:11434`            | Ollama server URL                                              |
| `SPRING_AI_OLLAMA_CHAT_OPTIONS_MODEL` | `llama3.1:8b`                       | Default model used when the request omits `model`              |
| `AI_SYSTEM_PROMPT`                    | (built-in)                          | System prompt injected on every chat request                   |
| `AI_MAX_INPUT_CHARS`                  | `4000`                              | User message truncation limit                                  |
| `AI_MAX_OUTPUT_TOKENS`                | `1024`                              | Maximum tokens per response                                    |
| `AI_TEMPERATURE`                      | `0.7`                               | Response creativity (0.0 = focused, 1.0 = creative)            |
| `AI_GUARD_ENABLED`                    | `true`                              | Prompt-injection guard on/off                                  |
| `BILLING_SERVICE_URI`                 | `http://foundation-billing-service` | Billing service base URL used by the plans tool                |

> Copy `.env.example` to `.env.local` / `.env.uat` / `.env.prd` and fill in values per environment.

## Maven Commands

```bash
# Build and test (skip Checkstyle during development)
./mvnw clean verify -Dcheckstyle.skip=true

# Run tests only
./mvnw test -Dcheckstyle.skip=true

# Explicit Checkstyle check
./mvnw checkstyle:check

# Coverage report → target/site/jacoco/index.html
./mvnw jacoco:report

# Production build
./mvnw clean package -Pproduction
```

## Docker

```bash
# Build image
docker build -t iqkv/foundation-ai-chat-service:latest .

# Run full stack (service + dependencies)
docker compose -f compose.container.yaml up -d
```

## Monitoring

| Endpoint                   | Description                 |
| -------------------------- | --------------------------- |
| `GET /actuator/health`     | Liveness + readiness probes |
| `GET /actuator/info`       | Build info and metadata     |
| `GET /actuator/metrics`    | Application metrics         |
| `GET /actuator/prometheus` | Prometheus scrape endpoint  |
| `GET /swagger-ui.html`     | API documentation           |

## Project Structure

```
.
├── docker/
│   ├── postgres/       # DB initialization scripts
│   ├── prometheus/     # Prometheus configuration
│   └── grafana/        # Grafana dashboards and datasources
├── src/main/java/com/iqkv/foundation/aichatservice/
│   ├── {feature}/      # Feature slice (vertical): REST resources, service, DTOs, mappers
│   ├── infrastructure/ # Spring config, security, MyBatis, RabbitMQ, platform context
│   └── shared/         # Common exceptions and utilities
└── src/main/resources/
    ├── mappers/        # MyBatis XML mappers
    └── db/changelog/   # Liquibase changelogs ({system,tenant})
```

## License

This project is licensed under the Apache License. See the [LICENSE](LICENSE) file for details.

## Branch Strategy

> **Template note:** The strategy below is the default shipped with this template. Replace it with whatever model fits your team — update branch names, CI triggers, and protection rules to match.

This template uses **scaled trunk-based development**:

- `dev` is the trunk — always stable and deployable
- Short-lived feature/bugfix branches merge into `dev` via pull request
- Releases are cut from `dev` as annotated tags (`v1.2.0`) — no separate release branch

```
dev  ← trunk
├── feature/*
├── bugfix/*
├── improvement/*
├── hotfix/*
└── rfc/*
```

## Contributing

Please read our [Contributing Guidelines](.github/CONTRIBUTING.md) and [Code of Conduct](.github/CODE_OF_CONDUCT.md).

---

## 🧩 Architecture

- **Spring AI**: Ollama `ChatClient` configured via `spring.ai.ollama.*`; the effective model comes from the per-request `model` field or `iqkv.ai.default-model`. Per-call options set the model, temperature, and output token budget. `getAvailablePlans` and `getCurrentUserProfile` are registered as tool callbacks and invoked by the model on demand.
- **Prompt guard**: `PromptGuard` normalises input and matches ordered rule groups (instruction override, system-prompt exfiltration, persona reset, role-delimiter smuggling, encoding probes) across English, German, French, Russian, and Bulgarian; non-Latin script is answered with a fixed English-only reply. Replies echoing the system prompt are replaced. Toggle with `iqkv.ai.guard.enabled`.
- **Persistence**: MyBatis with XML mappers + PostgreSQL; chat data lives in the system (`public`) schema. Liquibase runs system migrations plus per-tenant migrations via `TenantLiquibaseRunner`.
- **Messaging**: RabbitMQ consumer for `tenant.created` / `tenant.updated` events that provisions the tenant schema; failures are retried and dead-lettered. `iqkv.messaging.rabbitmq.enabled` toggle — disabled in base, enabled by the `local` profile and per-environment configmaps.
- **Security**: Spring Security + OAuth2 Resource Server; RS256 JWT validated via JWKS URI (deployed) or public key PEM (local/tests); `@PreAuthorize` on every endpoint; tenant context resolved before request handling.
- **Multi-tenancy**: `ROLLOUT_MODE` (`MULTI_TENANT` | `SINGLE_TENANT`) — must be identical across all platform services
- **Credential convention**: DB users follow `svc_{service}_dba`, RabbitMQ users follow `svc_{service}_rmq`
- **Observability**: Micrometer + Prometheus; structured JSON logging (Logstash encoder); health probes for Kubernetes
- **GitHub Integration**: Issue templates, labels, Dependabot, and CI workflows
- **Quality Tools**: Checkstyle, JaCoCo (60% gate), ArchUnit, commit convention enforcement

> See [AGENTS.md](AGENTS.md) for repository structure and agent guidelines.
