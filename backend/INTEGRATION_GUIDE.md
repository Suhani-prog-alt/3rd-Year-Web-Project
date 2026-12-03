# PS09 – AI Investor Pitch Arena: Backend Integration Guide

## Stack & Running Locally
- **Java**: 21+ (tested with JDK 24 targeting release 21)
- **Spring Boot**: 3.4.5
- **Database**: Persistent H2 in PostgreSQL mode (`backend/data/venturearena.mv.db`) + PostgreSQL profile (`--spring.profiles.active=postgres`)
- **PDF Processing**: Apache PDFBox 3.0.4
- **Real-time**: Raw WebSocket at `/ws` (matches frontend `VITE_WS_URL=ws://localhost:8080/ws`) + STOMP at `/ws-stomp` (SockJS) and `/ws-native`

### Run Commands (from repository root)
```bash
mvn -f backend/pom.xml test
mvn -f backend/pom.xml spring-boot:run
```

---

## Member 2 (React Frontend) Integration Contract

### Base URL, Health & CORS
- REST Base: `http://localhost:8080/api`
- Health Check: `GET /api/health` -> `{ status, application, demoMode, aiEngineConnected, aiEngineMode }`
- CORS allowed origins (`app.cors.allowed-origins`): `http://localhost:3000`, `http://localhost:5173`
- Optional Role Header (`app.security.demo-mode=true` by default): `X-User-Role: FOUNDER | HOST | INVESTOR | AUDIENCE | AI_ENGINE`

### REST Endpoints
- **Arena & Finance Preview**
  - `GET /api/investors` — Retrieve the 5 AI investor personas (`200 OK`)
  - `POST /api/finance/calculate` — Server-side `BigDecimal` financial calculator preview (`200 OK`)
- **Pitch Management**
  - `POST /api/pitches` — Create startup + pitch (`201 Created`)
  - `GET /api/pitches` — List all pitches (`200 OK`)
  - `GET /api/pitches/{id}` — Retrieve pitch details (`200 OK`)
  - `PUT /api/pitches/{id}` — Update startup/pitch details (`200 OK`)
  - `POST /api/pitches/upload` — `multipart/form-data` with field `file` (`.pdf`, max 15MB) and optional `pitchId` (`200 OK`)
  - `POST /api/pitches/{id}/upload` — `multipart/form-data` with field `file` (`.pdf`, max 15MB) (`200 OK`)
- **Negotiation**
  - `POST /api/pitches/{id}/start` — Start negotiation (`200 OK`)
  - `GET /api/pitches/{id}/session` — Current negotiation session + Q&A turns (`200 OK`)
  - `GET /api/pitches/{id}/turns` — List negotiation Q&A turns (`200 OK`)
  - `GET /api/pitches/{id}/investors` — Get the 5 arena investor personas (`200 OK`)
  - `POST /api/pitches/{id}/questions` — Submit investor question (`201 Created`)
  - `POST /api/pitches/{id}/answers` — Submit founder answer (`200 OK`)
  - `POST /api/pitches/{id}/advance` — Host advance turn/reopen (`200 OK`)
  - `POST /api/pitches/{id}/complete` — Host close session (`200 OK`)
- **Offers**
  - `GET /api/pitches/{id}/offers` — List offers for pitch (`200 OK`)
  - `POST /api/pitches/{id}/offers` — Create investment offer (`201 Created`)
  - `POST /api/offers/{id}/counter` — Submit counteroffer (`201 Created`)
  - `POST /api/offers/{id}/accept` — Accept offer (`200 OK`)
  - `POST /api/offers/{id}/reject` — Reject offer (`200 OK`)
- **Audience**
  - `GET /api/pitches/{id}/audience` — Current vote summary + approved feedback (`200 OK`)
  - `POST /api/pitches/{id}/audience-votes` — Submit/update vote (`INVEST`, `PASS`, `MAYBE`) (`200 OK`)
  - `POST /api/pitches/{id}/feedback` — Submit audience feedback (`201 Created`)
- **Scorecard & History**
  - `GET /api/pitches/{id}/scorecard` — Generate/retrieve scorecard (`200 OK`, excludes `privateFeedback`)
  - `GET /api/pitches/{id}/history` — Retrieve complete negotiation & deal history (`200 OK`)

### WebSocket / STOMP Events
- Connect to `/ws` (SockJS) or `/ws-native` (STOMP over WebSocket)
- Subscribe to `/topic/pitches/{pitchId}`
- Event payload shape (`ArenaEventMessage`):
  `{ "eventType": "...", "pitchId": 1, "timestamp": "...", "message": "...", "payload": { ... } }`
- Events emitted: `NEGOTIATION_STARTED`, `INVESTOR_QUESTION_PUBLISHED`, `FOUNDER_RESPONSE_RECEIVED`, `OFFER_CREATED`, `COUNTEROFFER_CREATED`, `DEAL_ACCEPTED`, `DEAL_REJECTED`, `AUDIENCE_VOTE_UPDATED`, `AUDIENCE_FEEDBACK_RECEIVED`, `SESSION_UPDATED`, `SESSION_COMPLETED`.

---

## Member 3 (AI Engine) Integration Contract

### Option A: External HTTP Service (Python FastAPI / Node / LLM microservice)
1. **Pull full pitch context**:
   - `GET /api/ai/pitches/{id}/context` (`X-User-Role: AI_ENGINE`) -> returns pitch, `extractedText`, session, 5 investors, turns, and offers.
2. **Push structured fields extracted from PDF**:
   - `POST /api/ai/pitches/{id}/extracted-fields` (`X-User-Role: AI_ENGINE`)
   - Body: `{ problemStatement, proposedSolution, marketSize, revenue, fundingRequirement, preMoneyValuation, traction, teamDetails }`
3. **Submit AI investor question**:
   - `POST /api/pitches/{id}/questions` (`X-User-Role: AI_ENGINE`) with `{ "investorId": 1, "question": "..." }`
4. **Submit AI investor assessments**:
   - Single: `POST /api/pitches/{id}/assessments` (`X-User-Role: AI_ENGINE`)
   - Batch (all 5 investors): `POST /api/ai/pitches/{id}/assessments/batch` (`X-User-Role: AI_ENGINE`)
   - Internal read (includes `privateFeedback`): `GET /api/ai/pitches/{id}/assessments` (`X-User-Role: AI_ENGINE | INVESTOR | HOST`)
5. **Optional outbound call from Backend -> AI Service**:
   - Set env `AI_ENGINE_BASE_URL=http://localhost:8000` so `RoutingAiEngineClient` automatically invokes `POST /extract`, `POST /generate-question`, and `POST /assess` on your AI service (with automatic safe fallback if unavailable).

### Option B: Azure OpenAI Integration (Member 3)
Set environment variables before starting `backend`:
- `AZURE_AI_ENDPOINT` — Azure OpenAI v1 base URL
- `AZURE_AI_KEY` — Azure deployment API key (never commit keys)
- `AZURE_AI_DEPLOYMENT` — deployment name (defaults to `gpt-4.1-mini`)

`RoutingAiEngineClient` automatically uses `AzurePitchAiService` when `AZURE_AI_ENDPOINT` and `AZURE_AI_KEY` are configured.
- Authenticated Host/AI assessment trigger: `POST /api/ai/pitches/{id}/assess` (`X-User-Role: HOST | AI_ENGINE`)
- Member 3 compatibility routes also active on `/api/member3/pdf/extract`, `/api/member3/personas`, `/api/member3/pitches/analyze`, `/api/member3/pitches/{pitchId}/investors/{personaId}/question`.

### Database Setup
- **Default Persistent H2 (PostgreSQL mode)**: Automatically creates and persists at `backend/data/venturearena.mv.db` (H2 console at `http://localhost:8080/h2-console`, JDBC URL `jdbc:h2:file:D:/My_Documents/Projects/3rd-Year-Web-Project/backend/data/venturearena;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_ON_EXIT=TRUE`, username `sa`, empty password).
- **PostgreSQL Production Profile**: Run with `--spring.profiles.active=postgres` and initialize using `backend/database/schema-postgresql.sql` and `backend/database/seed-investors.sql`.
