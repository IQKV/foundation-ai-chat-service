## 📜 API Documentation

Base path: `/api/v1/aichat`

All endpoints require a valid RS256 JWT issued by the IAM service unless marked as public.
The JWT must be passed as a `Bearer` token in the `Authorization` header.

Chat endpoints additionally require a resolvable tenant — either the `X-Tenant-ID` header or a
`tenant_id` claim in the JWT. Requests without a resolvable tenant are rejected with `400`.
Admin endpoints are cross-tenant and require no tenant header.

---

### Ping (Reachability Probes)

| Method | Path           | Auth                 | Description                                                           |
| ------ | -------------- | -------------------- | --------------------------------------------------------------------- |
| `GET`  | `/ping`        | public               | Unauthenticated reachability probe — no JWT or tenant header required |
| `GET`  | `/tenant/ping` | JWT + `X-Tenant-ID`  | Tenant-scoped probe — echoes resolved tenant key                      |
| `GET`  | `/admin/ping`  | JWT `PLATFORM_ADMIN` | Admin probe — echoes caller's `user_id` claim                         |

`GET /ping` is suitable for infrastructure health checks and smoke tests that run before auth is available.

`GET /tenant/ping` verifies that tenant resolution (from `X-Tenant-ID` header or JWT `tenant_id` claim) is working correctly.

`GET /admin/ping` confirms the caller's JWT is decoded correctly and carries the `PLATFORM_ADMIN` authority.

Response shapes:

```json
{ "message": "pong", "timestamp": "2026-10-06T12:30:46Z" }
```

```json
{ "message": "pong", "tenantKey": "xk7f2b9a", "timestamp": "2026-10-06T12:30:46Z" }
```

```json
{ "message": "pong", "actorId": "a1b2c3d4-...", "timestamp": "2026-10-06T12:30:46Z" }
```

---

### Chat

| Method   | Path                                  | Auth | Description                                                     |
| -------- | ------------------------------------- | ---- | --------------------------------------------------------------- |
| `POST`   | `/chat`                               | JWT  | Send a message; creates a new session if `sessionId` is omitted |
| `GET`    | `/chat/sessions`                      | JWT  | List the authenticated user's chat sessions (paginated)         |
| `GET`    | `/chat/sessions/{sessionId}/messages` | JWT  | Get message history for a session (paginated)                   |
| `DELETE` | `/chat/sessions/{sessionId}`          | JWT  | Delete a session and all its messages                           |

#### POST /chat — Send a message

Request body:

```json
{
    "sessionId": "6f54d678-4830-43fd-ab0a-314f8f445885",
    "content": "What is Spring AI?",
    "model": "llama3.1:8b"
}
```

- `sessionId` — optional. Omit to start a new conversation; include to continue an existing one.
- `content` — required and must not be blank.
- `model` — optional. When omitted, the configured default model (`iqkv.ai.default-model`) is used.

Response:

```json
{
    "sessionId": "6f54d678-4830-43fd-ab0a-314f8f445885",
    "sessionTitle": "What is Spring AI?",
    "reply": "Spring AI is a framework ...",
    "model": "llama3.1:8b",
    "timestamp": "2026-10-06T12:30:46.678684815Z"
}
```

- `sessionId` — the session UUID (newly created or existing).
- `sessionTitle` — set from the first 60 characters of the first user message.
- `reply` — the LLM's response. May take up to 3 minutes for long generations.
- `model` — the model that produced the reply.

Behaviour notes:

- **Blank input** (empty or only invisible characters) is rejected with `400`.
- **Oversized input** — `content` longer than `iqkv.ai.max-input-chars` is **truncated** (not rejected) before being sent to the model.
- **Prompt injection** — messages matching a guard rule are rejected with `400` before anything is persisted. The matched rule is logged but never returned.
- **Non-English input** — non-Latin script receives a fixed English-only reply; the message is still stored and the call returns `200`. No model call is made.
- **Empty model reply** — returns `502`.
- **System-prompt leak** — a reply that echoes the system prompt verbatim is replaced with a safe fallback reply.

> **Timeout note:** LLM inference can take 60–180 seconds depending on model and prompt length. The server connection timeout is configured to 180 seconds to accommodate this.

#### GET /chat/sessions — List sessions

Query parameters:

| Parameter | Type    | Default | Description       |
| --------- | ------- | ------- | ----------------- |
| `limit`   | integer | 20      | Page size         |
| `offset`  | integer | 0       | Zero-based offset |

Response:

```json
{
    "items": [
        {
            "id": "6f54d678-4830-43fd-ab0a-314f8f445885",
            "userId": "a1b2c3d4-...",
            "title": "What is Spring AI?",
            "model": "llama3.1:8b",
            "createdAt": "2026-10-06T12:00:00Z",
            "updatedAt": "2026-10-06T12:30:46Z"
        }
    ],
    "totalElements": 1
}
```

Sessions are ordered by `updated_at DESC` — most recent conversation first.

#### GET /chat/sessions/{sessionId}/messages — Get message history

Query parameters: `limit` (default 50), `offset` (default 0).

Response:

```json
{
    "items": [
        {
            "id": "msg-uuid",
            "sessionId": "6f54d678-...",
            "role": "USER",
            "content": "What is Spring AI?",
            "createdAt": "2026-10-06T12:30:40Z"
        },
        {
            "id": "msg-uuid-2",
            "sessionId": "6f54d678-...",
            "role": "ASSISTANT",
            "content": "Spring AI is a framework ...",
            "createdAt": "2026-10-06T12:30:46Z"
        }
    ],
    "totalElements": 2
}
```

Messages are ordered by `created_at ASC`. Message `role` values: `USER`, `ASSISTANT`, `SYSTEM`.

Only the session owner can read their session's messages. Attempts to access another user's session return `404`.

#### DELETE /chat/sessions/{sessionId} — Delete session

Returns `204 No Content`. Deleting a session cascades to all its messages (`ON DELETE CASCADE`).
Only the session owner can delete their own session; otherwise `404` is returned.

---

### Admin

| Method | Path                                   | Auth                 | Description                        |
| ------ | -------------------------------------- | -------------------- | ---------------------------------- |
| `GET`  | `/admin/sessions`                      | JWT `PLATFORM_ADMIN` | List all sessions across all users |
| `GET`  | `/admin/sessions/{sessionId}/messages` | JWT `PLATFORM_ADMIN` | Get messages for any session by ID |

Query parameters:

| Endpoint                               | Parameter | Default |
| -------------------------------------- | --------- | ------- |
| `/admin/sessions`                      | `limit`   | 100     |
| `/admin/sessions`                      | `offset`  | 0       |
| `/admin/sessions/{sessionId}/messages` | `limit`   | 200     |
| `/admin/sessions/{sessionId}/messages` | `offset`  | 0       |

Admin endpoints are cross-user and cross-tenant — no `X-Tenant-ID` or ownership check is applied.
Response shapes match the member endpoints. `GET /admin/sessions/{sessionId}/messages` returns `404`
if the session does not exist.

---

### Error Responses

All errors follow RFC 7807 `ProblemDetail` format:

```json
{
    "type": "about:blank",
    "title": "LLM Backend Error",
    "status": 502,
    "detail": "HTTP 404 - {\"error\":\"model 'llama3.2' not found\"}",
    "instance": "/api/v1/aichat/chat",
    "correlationId": "abc12345",
    "requestId": "req-a1b2c3d4"
}
```

| Status | When                                                                                                      |
| ------ | --------------------------------------------------------------------------------------------------------- |
| 400    | Validation failure (blank content), empty message, prompt-injection block, missing tenant, malformed body |
| 401    | Missing or invalid JWT                                                                                    |
| 403    | Insufficient authority (e.g. accessing admin endpoints), plan upgrade required                            |
| 404    | Session not found or not owned by the caller                                                              |
| 405    | HTTP method not supported                                                                                 |
| 406    | Response media type not acceptable                                                                        |
| 415    | Request media type not supported                                                                          |
| 502    | LLM backend error (Ollama unreachable, model not found, empty reply) or upstream Billing service error    |
| 500    | Unexpected internal error                                                                                 |

---

### Prompt Engineering & Guard Controls

The system prompt, token budgets, temperature, default model, and the prompt-injection guard are
configurable via environment variables — no rebuild required:

| Property                    | Env var                               | Default     | Description                                         |
| --------------------------- | ------------------------------------- | ----------- | --------------------------------------------------- |
| `iqkv.ai.system-prompt`     | `AI_SYSTEM_PROMPT`                    | (built-in)  | System message injected on every call               |
| `iqkv.ai.max-input-chars`   | `AI_MAX_INPUT_CHARS`                  | 4000        | User message truncation limit                       |
| `iqkv.ai.max-output-tokens` | `AI_MAX_OUTPUT_TOKENS`                | 1024        | Maximum tokens the LLM may generate per response    |
| `iqkv.ai.temperature`       | `AI_TEMPERATURE`                      | 0.7         | Response creativity (0.0 = focused, 1.0 = creative) |
| `iqkv.ai.default-model`     | `SPRING_AI_OLLAMA_CHAT_OPTIONS_MODEL` | llama3.1:8b | Model used when the request omits `model`           |
| `iqkv.ai.guard.enabled`     | `AI_GUARD_ENABLED`                    | true        | Prompt-injection guard on/off                       |

The model can call two platform tools on demand: `getAvailablePlans` (fetches plans from the Billing
service) and `getCurrentUserProfile` (reads the caller's name and plan from JWT claims).

---

### Interactive Documentation

Swagger UI is available at `http://localhost:8080/swagger-ui.html` when running locally.
The OpenAPI spec is served at `/api-docs`. The Gateway can aggregate the spec at `/api/v1/aichat/api-docs`.

> Auth legend: `public` = no token required; `JWT` = valid Bearer token; `JWT PLATFORM_ADMIN` = JWT with platform administrator authority.
