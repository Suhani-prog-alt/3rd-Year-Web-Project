# PS09 – AI Investor Pitch Arena (VentureArena AI)

A full-stack platform for an interactive **AI Investor Pitch Arena** where startup founders upload pitch deck PDFs, pitch to five distinct AI investor personas, negotiate equity and royalty term sheets in real time, receive live audience votes and feedback, and generate verified deal scorecards.

---

## Table of Contents
1. [Team & Repository Layout](#team--repository-layout)
2. [Tech Stack](#tech-stack)
3. [Prerequisites](#prerequisites)
4. [Running Locally (Step-by-Step)](#running-locally-step-by-step)
5. [Environment Variables & Profiles](#environment-variables--profiles)
6. [Database Setup (H2 & PostgreSQL)](#database-setup-h2--postgresql)
7. [Security & Validation Architecture](#security--validation-architecture)
8. [REST API & WebSocket Reference](#rest-api--websocket-reference)
9. [Running Tests & Building Production Artifacts](#running-tests--building-production-artifacts)
10. [Hosting & Production Deployment Guide](#hosting--production-deployment-guide)

---

## Team & Repository Layout

| Area | Responsibility | Folder / Key Files |
| :--- | :--- | :--- |
| **Backend (Member 1)** | Spring Boot REST APIs, JPA entities, `BigDecimal` financial engine, offer validation, negotiation state machine, PDFBox extraction, WebSockets | `backend/` ([pom.xml](backend/pom.xml), [INTEGRATION_GUIDE.md](backend/INTEGRATION_GUIDE.md)) |
| **Frontend (Member 2)** | React + Vite dashboard, Founder/Host/Audience workspaces, PDF preview, Negotiation Arena, Scorecard & Deal History | `src/`, `index.html`, `package.json`, `vite.config.js` |
| **AI Engineering (Member 3)** | Azure OpenAI persona Q&A, structured pitch extraction, private assessments, PDF magic-byte/page validation | `backend/src/main/java/com/venturearena/backend/service/AzurePitchAiService.java`, [MEMBER3.md](MEMBER3.md) |

> **Important Repository Note**: Always run Maven commands against `backend/pom.xml` (e.g., `mvn -f backend/pom.xml ...` or from inside `backend/`). The root `pom.xml` is an older Member 3 practice scaffold (`Java 25` / `Spring Boot 4.2.0`) kept during branch merge; the production backend is in `backend/`.

---

## Tech Stack

- **Backend**: Java 21+, Spring Boot 3.4.5 (Web, Data JPA, Validation, WebSocket/STOMP), Apache PDFBox 3.0.4, H2 Database (PostgreSQL compatibility mode), PostgreSQL JDBC Driver 42.7.5
- **Frontend**: React 18, React Router 6, Vite 6, Lucide Icons, PDF.js
- **AI Engine**: Azure OpenAI (`gpt-4.1-mini` via `AZURE_AI_ENDPOINT` & `AZURE_AI_KEY`), optional external HTTP AI microservice (`AI_ENGINE_BASE_URL`), or safe local `MockAiEngineClient` fallback

---

## Prerequisites

- **JDK 21+** (verified on JDK 24 targeting Java 21)
- **Apache Maven 3.9+** (verified on Maven 3.10.2)
- **Node.js 20.19+ or 22.12+** and **npm**
- **PostgreSQL 15+** *(optional — only required for production PostgreSQL hosting; H2 in PostgreSQL mode works out of the box locally)*

---

## Running Locally (Step-by-Step)

### 1. Start the Backend (Port `8080`)

From the repository root:

```bash
# Recommended for local development & UI testing (enables H2 console + demo role fallback)
mvn -f backend/pom.xml spring-boot:run -Dspring-boot.run.profiles=dev
```

Or from inside `backend/` (so `./data/venturearena.mv.db` stays inside `backend/data/`):

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Verify backend health:
```bash
curl http://localhost:8080/api/health
```

### 2. Optional: Enable Live Azure OpenAI (Member 3)
If omitted, the backend automatically uses `MockAiEngineClient` (never fabricating missing financial figures or scores).

**PowerShell:**
```powershell
$env:AZURE_AI_ENDPOINT="https://<your-resource>.openai.azure.com/openai/v1"
$env:AZURE_AI_KEY="<your-azure-api-key>"
$env:AZURE_AI_DEPLOYMENT="gpt-4.1-mini"
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**Bash / Linux / macOS:**
```bash
export AZURE_AI_ENDPOINT="https://<your-resource>.openai.azure.com/openai/v1"
export AZURE_AI_KEY="<your-azure-api-key>"
export AZURE_AI_DEPLOYMENT="gpt-4.1-mini"
mvn -f backend/pom.xml spring-boot:run -Dspring-boot.run.profiles=dev
```

### 3. Start the Frontend (Port `5173`)

In a second terminal at the repository root:

```bash
cp .env.example .env
npm install
npm run dev
```

`.env` wires the React app to the backend:
```env
VITE_API_BASE_URL=http://localhost:8080/api
VITE_WS_URL=ws://localhost:8080/ws
```

Open **http://localhost:5173** in your browser.

---

## Environment Variables & Profiles

| Variable | Default | Description |
| :--- | :--- | :--- |
| `SERVER_PORT` | `8080` | HTTP & WebSocket server port |
| `SPRING_PROFILES_ACTIVE` | *(default)* | Use `dev` locally (`application-dev.properties`), `postgres` in production (`application-postgres.properties`) |
| `DEMO_MODE` | `false` | When `false` (default), every protected API requires a valid `X-User-Role` header. Set `true` (or use `dev` profile) for headerless demo requests |
| `H2_CONSOLE_ENABLED` | `false` | Disabled by default for security; enabled in `dev` profile at `/h2-console` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Comma-separated allowed origins for both HTTP REST and WebSocket endpoints |
| `DB_URL` | `jdbc:h2:file:./data/venturearena;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_ON_EXIT=TRUE` | JDBC connection string |
| `DB_DRIVER` | `org.h2.Driver` | `org.h2.Driver` or `org.postgresql.Driver` |
| `DB_USERNAME` | `sa` | Database username |
| `DB_PASSWORD` | *(empty)* | Database password |
| `JPA_DDL_AUTO` | `update` | Use `validate` in hardened production after running schema SQL |
| `AZURE_AI_ENDPOINT` | *(empty)* | Azure OpenAI v1 base URL |
| `AZURE_AI_KEY` | *(empty)* | Azure OpenAI deployment key (never commit to git) |
| `AZURE_AI_DEPLOYMENT` | `gpt-4.1-mini` | Azure OpenAI model deployment name |
| `AI_ENGINE_BASE_URL` | *(empty)* | Optional external Python/Node AI service URL (`/extract`, `/generate-question`, `/assess`) |

---

## Database Setup (H2 & PostgreSQL)

### Option A: Persistent H2 File Database (Default Local Setup)
When run from `backend/`, Hibernate creates `backend/data/venturearena.mv.db` with all **11 tables** and seeds the **5 investor personas** (`Ava Sterling`, `Marcus Chen`, `Priya Mehta`, `Daniel Brooks`, `Sofia Laurent`).

To inspect via H2 Console (when running with `-Dspring-boot.run.profiles=dev`):
- **URL**: `http://localhost:8080/h2-console`
- **JDBC URL**: `jdbc:h2:file:./data/venturearena;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_ON_EXIT=TRUE`
- **User Name**: `sa` | **Password**: *(empty)*

### Option B: PostgreSQL (Production Setup)
1. Create database `venturearena` in PostgreSQL:
   ```sql
   CREATE DATABASE venturearena;
   ```
2. Apply schema and seed data:
   ```bash
   psql -U postgres -d venturearena -f backend/database/schema-postgresql.sql
   psql -U postgres -d venturearena -f backend/database/seed-investors.sql
   ```
3. Run the backend with the `postgres` profile:
   ```bash
   java -jar backend/target/pitch-arena-backend-0.0.1-SNAPSHOT.jar \
     --spring.profiles.active=postgres \
     --DB_URL=jdbc:postgresql://localhost:5432/venturearena \
     --DB_USERNAME=postgres \
     --DB_PASSWORD=<your-password>
   ```

---

## Security & Validation Architecture

- **Secure Defaults**: `DEMO_MODE=false` and `H2_CONSOLE_ENABLED=false` by default in `application.properties`.
- **Role-Aware Authorization (`X-User-Role`)**: Enforced on protected endpoints (`FOUNDER`, `HOST`, `INVESTOR`, `AUDIENCE`, `AI_ENGINE`). Only `/api/health` is unauthenticated by default.
- **CORS & WebSocket Origin Restriction**: Both HTTP (`/api/**`) and WebSocket (`/ws`, `/ws-stomp`, `/ws-native`) restrict origins strictly to `app.cors.allowed-origins` (no wildcard `*`).
- **Private Investor Feedback Isolation**: `InvestorAssessment.privateFeedback` is stripped from `GET /api/pitches/{id}/scorecard` and never broadcast on WebSockets; only `GET /api/ai/pitches/{id}/assessments` (`AI_ENGINE | INVESTOR | HOST`) can inspect it.
- **PDF & Financial Safety**: Validates `%PDF-` magic bytes, `.pdf` extension/MIME, 15 MB max file size, and 25-page cap; uses `java.math.BigDecimal` (`HALF_UP`) for all valuations, equity, founder ownership, and capped royalty payouts; uses `ObjectMapper` for `OfferHistory` JSON serialization.

---

## REST API & WebSocket Reference

### Core Endpoints
| Category | Method & Path | Roles | Description |
| :--- | :--- | :--- | :--- |
| **Health & Arena** | `GET /api/health` | Public | Backend & AI engine status |
| | `GET /api/investors` | All roles | List the 5 AI investor personas |
| | `POST /api/finance/calculate` | `FOUNDER, HOST, INVESTOR, AI_ENGINE` | Server-side `BigDecimal` calculator preview |
| **Pitch** | `POST /api/pitches` | `FOUNDER, HOST` | Create startup & pitch |
| | `GET /api/pitches` | All roles | List all pitches |
| | `GET /api/pitches/{id}` | All roles | Get pitch details |
| | `PUT /api/pitches/{id}` | `FOUNDER, HOST` | Update pitch details |
| | `POST /api/pitches/upload` | `FOUNDER, HOST` | Upload PDF (auto-creates draft pitch if `pitchId` omitted) |
| | `POST /api/pitches/{id}/upload` | `FOUNDER, HOST` | Upload & extract PDF into existing pitch |
| **Negotiation** | `POST /api/pitches/{id}/start` | `HOST, FOUNDER` | Start negotiation session |
| | `GET /api/pitches/{id}/session` | All roles | Get session state + Q&A turns |
| | `GET /api/pitches/{id}/turns` | All roles | List Q&A turns |
| | `GET /api/pitches/{id}/investors` | All roles | Get the 5 investors for pitch |
| | `POST /api/pitches/{id}/questions` | `INVESTOR, AI_ENGINE, HOST` | Submit/generate investor question |
| | `POST /api/pitches/{id}/answers` | `FOUNDER, HOST` | Submit founder answer & rotate turn |
| | `POST /api/pitches/{id}/advance` | `HOST` | Host advance turn / reopen from rejected |
| | `POST /api/pitches/{id}/complete` | `HOST` | Host close session |
| **Offers** | `GET /api/pitches/{id}/offers` | All roles | List offers for pitch |
| | `POST /api/pitches/{id}/offers` | `INVESTOR, AI_ENGINE, HOST` | Create investment offer |
| | `POST /api/offers/{id}/counter` | `FOUNDER, INVESTOR, AI_ENGINE, HOST` | Submit counteroffer |
| | `POST /api/offers/{id}/accept` | `FOUNDER, HOST` | Accept offer (locks competing offers) |
| | `POST /api/offers/{id}/reject` | `FOUNDER, HOST` | Reject offer |
| **Audience** | `GET /api/pitches/{id}/audience` | All roles | Vote summary + approved feedback |
| | `POST /api/pitches/{id}/audience-votes` | `AUDIENCE, HOST` | Submit/update vote (`INVEST`, `PASS`, `MAYBE`) |
| | `POST /api/pitches/{id}/feedback` | `AUDIENCE, HOST` | Submit audience feedback |
| **Scorecard** | `GET /api/pitches/{id}/scorecard` | All roles | Generate/fetch public scorecard |
| | `GET /api/pitches/{id}/history` | All roles | Full negotiation & deal audit history |
| **AI Integration** | `GET /api/ai/pitches/{id}/context` | `AI_ENGINE, HOST` | Full context payload for LLM engine |
| | `POST /api/ai/pitches/{id}/extracted-fields` | `AI_ENGINE, HOST` | Push structured AI-extracted fields |
| | `POST /api/ai/pitches/{id}/assess` | `AI_ENGINE, HOST` | Run & persist AI investor assessment |
| | `POST /api/ai/pitches/{id}/assessments/batch` | `AI_ENGINE, INVESTOR, HOST` | Persist up to 5 investor assessments |
| | `GET /api/ai/pitches/{id}/assessments` | `AI_ENGINE, INVESTOR, HOST` | Read internal assessments (with `privateFeedback`) |
| | `/api/member3/*` | Role-guarded | Compatibility routes (`/pdf/extract`, `/personas`, `/pitches/analyze`, `/pitches/{pitchId}/investors/{personaId}/question`) |

### WebSocket Endpoints
- **Raw WebSocket** (used by `src/services/socket.js`): `ws://<host>:8080/ws` — streams JSON `ArenaEventMessage` payloads (`NEGOTIATION_STARTED`, `INVESTOR_QUESTION_PUBLISHED`, `FOUNDER_RESPONSE_RECEIVED`, `OFFER_CREATED`, `COUNTEROFFER_CREATED`, `DEAL_ACCEPTED`, `DEAL_REJECTED`, `AUDIENCE_VOTE_UPDATED`, `AUDIENCE_FEEDBACK_RECEIVED`, `SESSION_UPDATED`, `SESSION_COMPLETED`).
- **STOMP Endpoints**: `/ws-stomp` (with SockJS) and `/ws-native` (native STOMP), topic `/topic/pitches/{pitchId}` (and `/topic/pitches/{pitchId}/questions`).

---

## Running Tests & Building Production Artifacts

### Backend Tests & Executable JAR
```bash
mvn -f backend/pom.xml test
mvn -f backend/pom.xml package
```
Builds the runnable JAR at `backend/target/pitch-arena-backend-0.0.1-SNAPSHOT.jar`.

### Frontend Production Build
```bash
npm run build
npm run preview
```
Outputs optimized static assets to `dist/`.

---

## Hosting & Production Deployment Guide

### 1. Deploy Backend + PostgreSQL (Render / Railway / AWS EC2 / VPS)
1. Provision a **PostgreSQL** database and apply [backend/database/schema-postgresql.sql](backend/database/schema-postgresql.sql) and [backend/database/seed-investors.sql](backend/database/seed-investors.sql).
2. Build the backend JAR:
   ```bash
   mvn -f backend/pom.xml clean package -DskipTests
   ```
3. Set production environment variables on your host:
   ```env
   SPRING_PROFILES_ACTIVE=postgres
   SERVER_PORT=8080
   DB_URL=jdbc:postgresql://<pg-host>:5432/venturearena
   DB_USERNAME=<pg-user>
   DB_PASSWORD=<pg-password>
   JPA_DDL_AUTO=validate
   DEMO_MODE=false
   H2_CONSOLE_ENABLED=false
   CORS_ALLOWED_ORIGINS=https://your-frontend-domain.com
   AZURE_AI_ENDPOINT=https://<your-resource>.openai.azure.com/openai/v1
   AZURE_AI_KEY=<your-azure-key>
   AZURE_AI_DEPLOYMENT=gpt-4.1-mini
   ```
4. Start command:
   ```bash
   java -jar backend/target/pitch-arena-backend-0.0.1-SNAPSHOT.jar
   ```

### 2. Deploy Frontend (Vercel / Netlify / Cloudflare Pages / Nginx)
1. Set build environment variables:
   ```env
   VITE_API_BASE_URL=https://api.your-domain.com/api
   VITE_WS_URL=wss://api.your-domain.com/ws
   ```
2. Build command: `npm run build` | Output directory: `dist`
3. If hosting behind **Nginx** on a single VPS, proxy `/api` and `/ws` to `http://127.0.0.1:8080` with WebSocket upgrade headers:
   ```nginx
   server {
       listen 80;
       server_name your-domain.com;

       root /var/www/pitch-arena/dist;
       index index.html;

       location / {
           try_files $uri /index.html;
       }

       location /api/ {
           proxy_pass http://127.0.0.1:8080/api/;
           proxy_set_header Host $host;
           proxy_set_header X-Real-IP $remote_addr;
       }

       location /ws {
           proxy_pass http://127.0.0.1:8080/ws;
           proxy_http_version 1.1;
           proxy_set_header Upgrade $http_upgrade;
           proxy_set_header Connection "Upgrade";
           proxy_set_header Host $host;
       }
   }
   ```
