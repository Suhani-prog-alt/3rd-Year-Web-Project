# PS09 – AI Investor Pitch Arena: Backend Integration Guide

## Stack & Running Locally
- **Java**: 21+ (tested with JDK 24 targeting release 21)
- **Spring Boot**: 3.4.5
- **Database**: H2 in PostgreSQL compatibility mode (default) + PostgreSQL profile (`--spring.profiles.active=postgres`)
- **PDF Processing**: Apache PDFBox 3.0.4
- **Real-time**: Spring WebSocket + STOMP (`/ws` with SockJS, `/ws-native` raw WebSocket)

### Run Commands (from repository root)
```bash
mvn -f backend/pom.xml test
mvn -f backend/pom.xml spring-boot:run
```

---

## Member 2 (React Frontend) Integration Contract

### Base URL & CORS
- REST Base: `http://localhost:8080/api`
- CORS allowed origins (`app.cors.allowed-origins`): `http://localhost:3000`, `http://localhost:5173`
- Optional Role Header (`app.security.demo-mode=true` by default): `X-User-Role: FOUNDER | HOST | INVESTOR | AUDIENCE | AI_ENGINE`

### REST Endpoints
- **Pitch Management**
  - `POST /api/pitches` — Create startup + pitch (`201 Created`)
  - `GET /api/pitches` — List all pitches (`200 OK`)
  - `GET /api/pitches/{id}` — Retrieve pitch details (`200 OK`)
  - `PUT /api/pitches/{id}` — Update startup/pitch details (`200 OK`)
  - `POST /api/pitches/{id}/upload` — `multipart/form-data` with field `file` (`.pdf`, max 10MB) (`200 OK`)
- **Negotiation**
  - `POST /api/pitches/{id}/start` — Start negotiation (`200 OK`)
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

### Database Setup
- **Default Persistent H2 (PostgreSQL mode)**: Automatically creates and persists at `backend/data/venturearena.mv.db` (H2 console at `http://localhost:8080/h2-console`, JDBC URL `jdbc:h2:file:./data/venturearena;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_ON_EXIT=TRUE`, username `sa`, empty password).
- **PostgreSQL Production Profile**: Run with `--spring.profiles.active=postgres` and initialize using `backend/database/schema-postgresql.sql` and `backend/database/seed-investors.sql` (Hibernate `ddl-auto=update` also creates tables automatically).
- **Audience**
  - `POST /api/pitches/{id}/audience-votes` — Submit/update vote (`INVEST`, `PASS`, `MAYBE`) (`200 OK`)
  - `POST /api/pitches/{id}/feedback` — Submit audience feedback (`201 Created`)
- **Scorecard & History**
  - `GET /api/pitches/{id}/scorecard` — Generate/retrieve scorecard (`200 OK`)
  - `GET /api/pitches/{id}/history` — Retrieve complete negotiation & deal history (`200 OK`)

### WebSocket / STOMP Events
- Connect to `/ws` (SockJS) or `/ws-native` (STOMP over WebSocket)
- Subscribe to `/topic/pitches/{pitchId}`
- Event payload shape (`ArenaEventMessage`):
  `{ "eventType": "...", "pitchId": 1, "timestamp": "...", "message": "...", "payload": { ... } }`
- Events emitted: `NEGOTIATION_STARTED`, `INVESTOR_QUESTION_PUBLISHED`, `FOUNDER_RESPONSE_RECEIVED`, `OFFER_CREATED`, `COUNTEROFFER_CREATED`, `DEAL_ACCEPTED`, `DEAL_REJECTED`, `AUDIENCE_VOTE_UPDATED`, `AUDIENCE_FEEDBACK_RECEIVED`, `SESSION_UPDATED`, `SESSION_COMPLETED`.

---

## Member 3 (AI Engine) Integration Contract

1. Implement `com.venturearena.backend.service.AiEngineClient` as a `@Primary` `@Service` bean to replace `MockAiEngineClient`:
   - `extractStructuredFields(String rawPdfText)`
   - `generateInvestorQuestion(Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history)`
   - `generateAssessment(Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history)`
2. Or call `POST /api/pitches/{id}/assessments` with `X-User-Role: AI_ENGINE` to persist investor scores (`businessScore`, `marketScore`, `financialScore`, `technologyScore`, `riskScore`, `overallScore`, `strengths`, `weaknesses`, `privateFeedback`).
3. `privateFeedback` is persisted in `investor_assessments` and is automatically stripped from public `ScorecardResponse` and WebSocket broadcasts.
4. Set `AI_API_KEY` via environment variable (`app.ai.api-key=${AI_API_KEY:}`). Never commit keys.
