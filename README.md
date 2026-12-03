# PS09 – AI Investor Pitch Arena (VentureArena AI)

Full-stack web platform for an interactive **AI Investor Pitch Arena** where founders pitch startups, upload pitch deck PDFs, negotiate equity/royalty deals with five AI investor personas, receive real-time audience votes and feedback, and generate verified deal scorecards.

---

## Team Architecture

| Role | Scope | Location |
| :--- | :--- | :--- |
| **Member 1 – Backend Lead** | Spring Boot REST APIs, database schema, `BigDecimal` financial calculation engine, offer validation, negotiation state machine, PDFBox extraction, WebSockets, integration | `backend/` |
| **Member 2 – Frontend** | React + Vite dashboard, role workspaces, negotiation arena UI, audience & host panels, scorecard UI | `src/`, `index.html`, `vite.config.js` |
| **Member 3 – AI Engineering** | Azure OpenAI persona prompts, structured pitch analysis, private investor assessments, PDF validation rules | `backend/.../service/AzurePitchAiService.java`, `MEMBER3.md` |

---

## Tech Stack

- **Backend**: Java 21+, Spring Boot 3.4.5 (Web, Data JPA, Validation, WebSocket/STOMP), Apache PDFBox 3.0.4, H2 Database (PostgreSQL compatibility mode) & PostgreSQL driver
- **Frontend**: React 18, React Router 6, Vite 6, Lucide Icons, PDF.js
- **AI Engine**: Azure OpenAI (`gpt-4.1-mini` via `AZURE_AI_ENDPOINT` / `AZURE_AI_KEY`) or external HTTP AI microservice (`AI_ENGINE_BASE_URL`), with a safe `MockAiEngineClient` fallback

---

## Quick Start

### 1. Run the Spring Boot Backend (Port `8080`)
Requires **JDK 21+** (tested with JDK 24) and **Maven 3.9+**.

```bash
mvn -f backend/pom.xml test
mvn -f backend/pom.xml spring-boot:run
```

> **Optional Azure OpenAI Configuration** (omit to run in safe fallback mode):
> ```powershell
> $env:AZURE_AI_ENDPOINT="https://<your-resource>.openai.azure.com/openai/v1"
> $env:AZURE_AI_KEY="<your-azure-api-key>"
> $env:AZURE_AI_DEPLOYMENT="gpt-4.1-mini"
> mvn -f backend/pom.xml spring-boot:run
> ```

### 2. Run the React Frontend (Port `5173`)
Requires **Node.js 20.19+ or 22.12+** and **npm**.

```bash
cp .env.example .env
npm install
npm run dev
```

`.env` connects the frontend directly to the Spring Boot backend:
```env
VITE_API_BASE_URL=http://localhost:8080/api
VITE_WS_URL=ws://localhost:8080/ws
```

---

## Database Setup

### Default Persistent H2 (PostgreSQL Compatibility Mode)
Automatically initializes at `backend/data/venturearena.mv.db` with all 11 tables and the 5 seeded investor personas (`Ava Sterling`, `Marcus Chen`, `Priya Mehta`, `Daniel Brooks`, `Sofia Laurent`).

- **H2 Web Console**: `http://localhost:8080/h2-console`
- **JDBC URL**: `jdbc:h2:file:./data/venturearena;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_ON_EXIT=TRUE` *(use the absolute path if running outside `backend/`)*
- **Username**: `sa` | **Password**: *(blank)*

### PostgreSQL Profile
Run with `--spring.profiles.active=postgres` and initialize using:
- [backend/database/schema-postgresql.sql](backend/database/schema-postgresql.sql)
- [backend/database/seed-investors.sql](backend/database/seed-investors.sql)

---

## Backend Modules (`backend/src/main/java/com/venturearena/backend/`)

- `entity/` & `repository/`: 11 JPA entities (`Startup`, `Pitch`, `InvestorPersona`, `NegotiationSession`, `NegotiationTurn`, `Offer`, `OfferHistory`, `InvestorAssessment`, `AudienceVote`, `AudienceFeedback`, `Scorecard`).
- `service/FinancialCalculationService.java`: Exact `BigDecimal` math (`HALF_UP`) for post-money valuation, equity dilution %, founder ownership %, implied pre-money valuation, royalty payouts, and royalty cap enforcement.
- `service/OfferValidationService.java`: Server-side validation of investment/valuation positivity, equity/royalty bounds, future deadlines, expired/rejected offer rejection, duplicate acceptance prevention, and `OfferHistory` auditing.
- `service/NegotiationService.java`: Controlled state machine (`CREATED` → `PITCH_UPLOADED` → `PITCH_REVIEW` → `NEGOTIATION_ACTIVE` → `OFFER_PENDING` / `COUNTER_PENDING` → `DEAL_ACCEPTED` / `DEAL_REJECTED` → `COMPLETED`) with single active investor turn enforcement.
- `service/PitchExtractionService.java`: PDFBox 3.0.4 text extraction with `%PDF-` magic-bytes check, 15 MB size limit, and 25-page cap.
- `service/ScorecardService.java`: Aggregates startup/pitch details, financial calculations, audience tally, deal history, and investor assessments (stripping `privateFeedback` from public scorecards and never fabricating missing AI scores).
- `config/`: CORS (`localhost:3000`, `localhost:5173`), role-aware demo interceptor (`X-User-Role`), raw WebSocket (`/ws`), and STOMP endpoints (`/ws-stomp`, `/ws-native`).

---

## Key REST & WebSocket Endpoints

| Domain | Endpoints |
| :--- | :--- |
| **Health & Arena** | `GET /api/health`, `GET /api/investors`, `POST /api/finance/calculate` |
| **Pitch Management** | `POST /api/pitches`, `GET /api/pitches`, `GET /api/pitches/{id}`, `PUT /api/pitches/{id}`, `POST /api/pitches/upload`, `POST /api/pitches/{id}/upload` |
| **Negotiation** | `POST /api/pitches/{id}/start`, `GET /api/pitches/{id}/session`, `GET /api/pitches/{id}/turns`, `GET /api/pitches/{id}/investors`, `POST /api/pitches/{id}/questions`, `POST /api/pitches/{id}/answers`, `POST /api/pitches/{id}/advance`, `POST /api/pitches/{id}/complete` |
| **Offers** | `GET /api/pitches/{id}/offers`, `POST /api/pitches/{id}/offers`, `POST /api/offers/{id}/counter`, `POST /api/offers/{id}/accept`, `POST /api/offers/{id}/reject` |
| **Audience** | `GET /api/pitches/{id}/audience`, `POST /api/pitches/{id}/audience-votes`, `POST /api/pitches/{id}/feedback` |
| **Scorecard & History** | `GET /api/pitches/{id}/scorecard`, `GET /api/pitches/{id}/history` |
| **AI Integration** | `GET /api/ai/pitches/{id}/context`, `POST /api/ai/pitches/{id}/extracted-fields`, `POST /api/ai/pitches/{id}/assess`, `POST /api/ai/pitches/{id}/assessments/batch`, `GET /api/ai/pitches/{id}/assessments`, `/api/member3/*` |
| **Real-time WebSocket** | Raw JSON broadcast on `ws://localhost:8080/ws` and STOMP `/topic/pitches/{pitchId}` (SockJS `/ws-stomp`, native `/ws-native`) |

See [backend/INTEGRATION_GUIDE.md](backend/INTEGRATION_GUIDE.md) for detailed payload contracts and role headers.

---

## Verification

Run the backend unit and integration test suite:
```bash
mvn -f backend/pom.xml test
```
All 16 tests (`FinancialCalculationServiceTest`, `OfferValidationServiceTest`, `ArenaWebSocketServiceTest`, `PitchArenaIntegrationTest`, and `IntegrationEndpointsTest`) pass with `0` failures and `0` errors.
