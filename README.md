# Foundation AI Chat Service 💬

Spring AI integration template on the iQ Key Value platform. Demonstrates how to wire a multi-tenant, JWT-secured chat endpoint to a local Ollama instance within the standard foundation microservice layout. Works with any OpenAI-compatible provider via config.

## About

The AI Chat service provides a production-ready starting point for LLM-backed conversational features:

- **Spring AI Integration** — chat client pre-wired to a local Ollama instance by default; swap to any OpenAI-compatible provider via `spring.ai.*` config with no code changes
- **Multi-Tenant Isolation** — tenant context resolved from the `X-Tenant-ID` header or JWT `tenant_id` claim before every request; each tenant's schema is provisioned independently
- **Conversation Persistence** — chat sessions and message history stored in PostgreSQL via MyBatis; Liquibase manages system and per-tenant schema migrations
- **LLM Function Calling** — the model can call `getAvailablePlans` (Billing service) and `getCurrentUserProfile` (JWT claims) to answer account and plan questions
- **Prompt-Injection Guard** — `PromptGuard` normalises input, rejects injection attempts, restricts the assistant to English, and suppresses replies that echo the system prompt
- **Security** — stateless JWT resource server (RS256); the public ping endpoint is open, chat endpoints require a valid token and tenant, admin endpoints require `PLATFORM_ADMIN`

## Quick Links

- [API Documentation](./docs/api/README.md)
- [Architecture Overview](./docs/architecture/README.md)
- [Deployment Guide](./docs/deployment/README.md)
- [Contributing Guidelines](.github/CONTRIBUTING.md)

## API

Base path: `/api/v1/aichat`

### Ping

| Method | Path           | Auth                 | Description                                                           |
| :----- | :------------- | :------------------- | :-------------------------------------------------------------------- |
| `GET`  | `/ping`        | public               | Unauthenticated reachability probe — no JWT or tenant header required |
| `GET`  | `/tenant/ping` | JWT + `X-Tenant-ID`  | Tenant-scoped probe — echoes the resolved tenant key                  |
| `GET`  | `/admin/ping`  | JWT `PLATFORM_ADMIN` | Admin probe — echoes the caller's `user_id` claim                     |

### Chat

All chat endpoints require a valid JWT **and** a resolved tenant (`X-Tenant-ID` header or `tenant_id` claim).

| Method   | Path                                  | Auth | Description                                                     |
| :------- | :------------------------------------ | :--- | :-------------------------------------------------------------- |
| `POST`   | `/chat`                               | JWT  | Send a message; creates a new session if `sessionId` is omitted |
| `GET`    | `/chat/sessions`                      | JWT  | List the authenticated user's chat sessions (paginated)         |
| `GET`    | `/chat/sessions/{sessionId}/messages` | JWT  | Get message history for a session (paginated)                   |
| `DELETE` | `/chat/sessions/{sessionId}`          | JWT  | Delete a session and its message history (cascades)             |

### Admin

Admin endpoints operate cross-tenant — no `X-Tenant-ID` header or ownership check is applied.

| Method | Path                                   | Auth                 | Description                                    |
| :----- | :------------------------------------- | :------------------- | :--------------------------------------------- |
| `GET`  | `/admin/sessions`                      | JWT `PLATFORM_ADMIN` | List all sessions across all users (paginated) |
| `GET`  | `/admin/sessions/{sessionId}/messages` | JWT `PLATFORM_ADMIN` | Get messages for any session (paginated)       |

> Auth legend: `public` = no token; `JWT` = valid Bearer token required; `JWT PLATFORM_ADMIN` = platform administrator authority required.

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

## Observability

- **Actuator** (management port `8081`): `health`, `info`, `metrics`, `prometheus`
- **Logging**: structured JSON via the Logstash encoder; every request carries a `correlationId` (propagated from `X-Correlation-ID` or generated) in the MDC and response header
- Errors are returned as RFC 7807 `ProblemDetail` including `correlationId` and `requestId`

## Prerequisites

- JDK 25 (Eclipse Temurin)
- Maven 3.9+
- Node.js >= 22.15.0 & pnpm >= 10.33.2 (git hooks)
- Docker & Docker Compose
- [Ollama](https://ollama.com) running locally with at least one model pulled (e.g. `ollama pull llama3.2`)

## Quick Start

```bash
# Clone the repository
git clone https://github.com/IQKV/foundation-ai-chat-service.git
cd foundation-ai-chat-service

# Install git hooks
pnpm install

# Pull a model into Ollama (one-time)
ollama pull llama3.2

# Copy environment variables
cp .env.example .env.local
# Defaults point to Ollama on localhost:11434 — no edits needed for first-run

# Start infrastructure dependencies (PostgreSQL, RabbitMQ, Ollama, DbGate, etc.)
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

> Copy `.env.example` to `.env.local` / `.env.uat` / `.env.prd` and fill in values per environment. The defaults point to a local Ollama instance — no API key needed for local development. To switch to OpenAI or another provider, replace the `SPRING_AI_OLLAMA_*` variables with the corresponding `SPRING_AI_OPENAI_*` ones and add `SPRING_AI_OPENAI_API_KEY`.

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

# Run with full platform stack
docker compose -f compose.container.yaml up -d
```

## Monitoring

| Endpoint                   | Description                      |
| :------------------------- | :------------------------------- |
| `GET /actuator/health`     | Liveness + readiness probes      |
| `GET /actuator/info`       | Build info and platform metadata |
| `GET /actuator/metrics`    | Application metrics              |
| `GET /actuator/prometheus` | Prometheus scrape endpoint       |
| `GET /swagger-ui.html`     | API documentation                |

## Project Structure

```
src/main/java/com/iqkv/foundation/aichatservice/
├── chat/             # AI chat feature slice
│   ├── ChatRestResource.java         # Member REST surface
│   ├── AdminChatRestResource.java    # Admin REST surface
│   ├── ChatService.java / Impl.java  # Service contract + implementation
│   ├── ChatSession*.java             # Session model + MyBatis mapper
│   ├── ChatMessage*.java             # Message model + MyBatis mapper
│   ├── MessageRole.java              # USER | ASSISTANT | SYSTEM
│   ├── PromptGuard.java              # Prompt-injection / language guard
│   └── dto/                          # Request/response records + static mapper
├── ping/             # Reachability probe slice (public / tenant / admin)
├── infrastructure/   # Cross-cutting concerns: config, security, persistence, messaging, context
├── shared/           # Common exceptions and utilities
└── AiChatServiceApplication.java
```

## License

This project is licensed under the Apache License. See the [LICENSE](LICENSE) file for details.

## Contributing

Please read our [Contributing Guidelines](.github/CONTRIBUTING.md) and [Code of Conduct](.github/CODE_OF_CONDUCT.md).

---

## 🧩 Architecture

- **Spring AI**: Ollama `ChatClient` configured via `spring.ai.ollama.*`; the effective model comes from the per-request `model` field or `iqkv.ai.default-model`. Per-call options set the model, temperature, and output token budget. `getAvailablePlans` and `getCurrentUserProfile` are exposed as tool callbacks; the model invokes them on demand
- **Prompt guard**: input is normalised (NFKC, invisible/bidi controls removed) and matched against ordered rule groups — instruction override, system-prompt exfiltration, persona reset, role-delimiter smuggling, encoding probes — across English, German, French, Russian, and Bulgarian. Non-Latin input is answered with a fixed English-only reply; replies echoing the system prompt are replaced. Toggle via `iqkv.ai.guard.enabled`
- **Persistence**: MyBatis with XML mappers + PostgreSQL; `chat_sessions` and `chat_messages` live in the system (`public`) schema with a cascade-delete FK. Liquibase runs system migrations and per-tenant migrations via `TenantLiquibaseRunner`
- **Messaging**: RabbitMQ consumer for `tenant.created` / `tenant.updated` events that provisions the tenant schema; failures are retried (bounded) and dead-lettered to a service DLQ. `iqkv.messaging.rabbitmq.enabled` toggle — disabled in base, enabled per environment
- **Security**: Spring Security + OAuth2 Resource Server; RS256 JWT validated via JWKS URI (deployed) or a classpath PEM public key (local/tests); `@PreAuthorize` on every endpoint; tenant context resolved before request handling
- **Multi-tenancy**: `ROLLOUT_MODE` (`MULTI_TENANT` | `SINGLE_TENANT`) — must be identical across all platform services
- **Observability**: Micrometer + Prometheus; structured JSON logging with Logstash encoder; health probes for Kubernetes readiness/liveness
- **Quality Tools**: Checkstyle, JaCoCo (60% gate), ArchUnit, commit convention enforcement

> See [AGENTS.md](AGENTS.md) for repository structure and agent guidelines.
