# Foundation AI Chat Service

GitHub template demonstrating Spring AI integration on the iQ Key Value platform. Extends
the standard foundation microservice layout with a working chat feature backed by Ollama —
use it as a starting point for services that need locally-hosted LLM-backed conversational
capabilities.

![CI](https://img.shields.io/github/actions/workflow/status/IQKV/foundation-ai-chat-service/build-maven-project.yml?label=CI)
![License](https://img.shields.io/github/license/IQKV/foundation-ai-chat-service)

## Quick Links

- [API Documentation](./docs/api/README.md)
- [Architecture Overview](./docs/architecture/README.md)
- [Deployment Guide](./docs/deployment/README.md)
- [Contributing Guidelines](.github/CONTRIBUTING.md)

---

## What this service does

The AI Chat service adds LLM-backed conversational capability to the platform within the
standard foundation microservice layout.

**Chat** — users send messages to a session-aware chat endpoint. Sessions and message
history are stored in PostgreSQL. The model is selected per request; when omitted it falls
back to the configured default. The model can call two built-in tools on demand:
`getAvailablePlans` (fetches the billing plan catalog) and `getCurrentUserProfile`
(reads the caller's JWT claims), so it can answer account and plan questions without
leaving the service.

**Prompt guard** — `PromptGuard` normalises input (NFKC, invisible/bidi controls removed)
and matches it against ordered rule groups covering instruction override, system-prompt
exfiltration, persona reset, role-delimiter smuggling, and encoding probes — across
English, German, French, Russian, and Bulgarian. Non-Latin input receives a fixed
English-only reply. Replies that echo the system prompt are replaced. Toggleable via
`iqkv.ai.guard.enabled`.

**Multi-tenancy** — tenant context is resolved from `X-Tenant-ID` or the JWT `tenant_id`
claim before every request. Each tenant's schema is provisioned independently via Liquibase
when IAM delivers a `tenant.created` event over RabbitMQ.

**Security** — stateless JWT resource server (RS256). The public ping endpoint is open;
chat endpoints require a valid token and tenant; admin endpoints require `PLATFORM_ADMIN`.

---

## Template Usage

1. Click **[Use this template](https://github.com/IQKV/foundation-ai-chat-service/generate)**
   to create your repository.
2. Replace all `aichat` / `AiChatService` tokens with your service name.
3. Update `pom.xml` — `artifactId`, `name`, `description`, `start-class`.
4. Rename the Java package from `com.iqkv.foundation.aichatservice` to your package.
5. Adjust or extend the Spring AI chat feature for your use case.
6. Remove unused dependencies from `pom.xml` (e.g. `spring-ai-starter-model-ollama`,
   `shedlock-*` if no AI or scheduled jobs are needed).

---

## API

Base path: `/api/v1/aichat`

### Ping

| Method | Path           | Auth                 | Description                                          |
| ------ | -------------- | -------------------- | ---------------------------------------------------- |
| `GET`  | `/ping`        | public               | Unauthenticated reachability probe                   |
| `GET`  | `/tenant/ping` | JWT + `X-Tenant-ID`  | Tenant-scoped probe — echoes the resolved tenant key |
| `GET`  | `/admin/ping`  | JWT `PLATFORM_ADMIN` | Admin probe — echoes the caller's `user_id` claim    |

### Chat

All chat endpoints require a valid JWT and a resolved tenant.

| Method   | Path                                  | Auth | Description                                                     |
| -------- | ------------------------------------- | ---- | --------------------------------------------------------------- |
| `POST`   | `/chat`                               | JWT  | Send a message; creates a new session if `sessionId` is omitted |
| `GET`    | `/chat/sessions`                      | JWT  | List the authenticated user's chat sessions (paginated)         |
| `GET`    | `/chat/sessions/{sessionId}/messages` | JWT  | Get message history for a session (paginated)                   |
| `DELETE` | `/chat/sessions/{sessionId}`          | JWT  | Delete a session and its message history                        |

### Admin

Cross-tenant — no `X-Tenant-ID` header or ownership check applied.

| Method | Path                                   | Auth                 | Description                                    |
| ------ | -------------------------------------- | -------------------- | ---------------------------------------------- |
| `GET`  | `/admin/sessions`                      | JWT `PLATFORM_ADMIN` | List all sessions across all users (paginated) |
| `GET`  | `/admin/sessions/{sessionId}/messages` | JWT `PLATFORM_ADMIN` | Get messages for any session (paginated)       |

---

## Tech Stack

- Java 25 / Spring Boot 4.x
- Spring AI with Ollama (default; switchable to any OpenAI-compatible provider)
- MyBatis + PostgreSQL 17 · Liquibase (system + per-tenant migrations)
- RabbitMQ — tenant provisioning events
- Spring Security + OAuth2 Resource Server (RS256 JWT)
- ShedLock · Micrometer + Prometheus · springdoc-openapi

---

## Prerequisites

- JDK 25 (Eclipse Temurin)
- Maven 3.9+
- Node.js >= 22.15.0 & pnpm >= 10.33.2 (git hooks)
- Docker & Docker Compose
- [Ollama](https://ollama.com) running locally with at least one model pulled
  (e.g. `ollama pull llama3.2`)

## Quick Start

```bash
git clone https://github.com/IQKV/foundation-ai-chat-service.git my-service
cd my-service

pnpm install          # git hooks

ollama pull llama3.2  # one-time

cp .env.example .env.local
# Defaults point to Ollama on localhost:11434 — no edits needed for first run

docker compose up -d  # PostgreSQL, RabbitMQ, Ollama

SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
# → API:      http://localhost:8080
# → Actuator: http://localhost:8081/actuator/health
# → Swagger:  http://localhost:8080/swagger-ui.html
```

## Environment Variables

| Variable                              | Default                             | Description                                                   |
| ------------------------------------- | ----------------------------------- | ------------------------------------------------------------- |
| `DB_HOST`                             | `localhost`                         | PostgreSQL host                                               |
| `DB_PORT`                             | `5432`                              | PostgreSQL port                                               |
| `DB_NAME`                             | `aichatservice`                     | Database name                                                 |
| `DB_USERNAME`                         | `svc_aichat_dba`                    | Database user                                                 |
| `DB_PASSWORD`                         | `svc_aichat_dba`                    | Database password                                             |
| `RABBITMQ_HOST`                       | `localhost`                         | RabbitMQ host                                                 |
| `RABBITMQ_PORT`                       | `5672`                              | RabbitMQ AMQP port                                            |
| `RABBITMQ_USERNAME`                   | `svc_aichat_rmq`                    | RabbitMQ user                                                 |
| `RABBITMQ_PASSWORD`                   | `svc_aichat_rmq`                    | RabbitMQ password                                             |
| `MESSAGING_ENABLED`                   | `false`                             | Enables RabbitMQ listeners                                    |
| `SPRING_PROFILES_ACTIVE`              | `local`                             | Active Spring profile                                         |
| `ROLLOUT_MODE`                        | `MULTI_TENANT`                      | `MULTI_TENANT` or `SINGLE_TENANT`                             |
| `JWT_JWKS_URI`                        | _(blank)_                           | IAM JWKS endpoint (K8s); when blank the classpath PEM is used |
| `JWT_PUBLIC_KEY_PATH`                 | `classpath:keys/public.pem`         | RSA public key PEM fallback                                   |
| `SPRING_AI_OLLAMA_BASE_URL`           | `http://localhost:11434`            | Ollama server URL                                             |
| `SPRING_AI_OLLAMA_CHAT_OPTIONS_MODEL` | `llama3.1:8b`                       | Default model when request omits `model`                      |
| `AI_SYSTEM_PROMPT`                    | _(built-in)_                        | System prompt injected on every chat request                  |
| `AI_MAX_INPUT_CHARS`                  | `4000`                              | User message truncation limit                                 |
| `AI_MAX_OUTPUT_TOKENS`                | `1024`                              | Maximum tokens per response                                   |
| `AI_TEMPERATURE`                      | `0.7`                               | Response creativity (0.0 = focused, 1.0 = creative)           |
| `AI_GUARD_ENABLED`                    | `true`                              | Prompt-injection guard on/off                                 |
| `BILLING_SERVICE_URI`                 | `http://foundation-billing-service` | Billing service base URL for the plans tool                   |

> Copy `.env.example` to `.env.local` / `.env.uat` / `.env.prd`. To switch to OpenAI,
> replace `SPRING_AI_OLLAMA_*` vars with `SPRING_AI_OPENAI_*` and add
> `SPRING_AI_OPENAI_API_KEY`.

## Maven Commands

```bash
./mvnw clean verify -Dcheckstyle.skip=true   # Build and test
./mvnw test -Dcheckstyle.skip=true           # Tests only
./mvnw checkstyle:check                       # Explicit style check
./mvnw jacoco:report                          # Coverage → target/site/jacoco/
./mvnw clean package -Pproduction            # Production build
```

## Docker

```bash
# Infrastructure only (run service from IDE)
docker compose up -d

# Full stack including service container
docker build -t iqkv/foundation-ai-chat-service:latest .
docker compose -f compose.container.yaml up -d
```

## Monitoring

| Endpoint                   | Description                      |
| -------------------------- | -------------------------------- |
| `GET /actuator/health`     | Liveness + readiness probes      |
| `GET /actuator/info`       | Build info and platform metadata |
| `GET /actuator/prometheus` | Prometheus scrape endpoint       |
| `GET /swagger-ui.html`     | Swagger UI                       |

Every request carries a `correlationId` (from `X-Correlation-ID` or generated) in the MDC
and response header. Errors are returned as RFC 7807 `ProblemDetail` including
`correlationId` and `requestId`.

## Project Structure

```
src/main/java/com/iqkv/foundation/aichatservice/
├── chat/             # AI chat feature slice
│   ├── ChatRestResource.java / AdminChatRestResource.java
│   ├── ChatService.java / ChatServiceImpl.java
│   ├── ChatSession*.java / ChatMessage*.java / MessageRole.java
│   ├── PromptGuard.java
│   └── dto/          # Request/response records + static mapper
├── ping/             # Reachability probe slice (public / tenant / admin)
├── infrastructure/   # Config, security, persistence, messaging, platform context
├── shared/           # Common exceptions and utilities
└── AiChatServiceApplication.java
```

> See [AGENTS.md](AGENTS.md) for repository structure and agent guidelines.

---

## License

Apache License 2.0 — see [LICENSE](LICENSE).

## Contributing

[Contributing Guidelines](.github/CONTRIBUTING.md) · [Code of Conduct](.github/CODE_OF_CONDUCT.md)
