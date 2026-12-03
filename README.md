# AI Investor Pitch Arena

A responsive React frontend for an educational AI investor negotiation simulation.

## Included screens

1. Landing page
2. Role selection (Founder, Host, Audience, Admin)
3. Founder dashboard
4. PDF upload and extraction review
5. Negotiation arena
6. Five AI investor profile cards
7. Live question and answer panel
8. Offer and counteroffer interface
9. Audience dashboard with voting and feedback
10. Host control panel
11. Final scorecard with valuation and dilution calculations
12. Deal history with search, filters and CSV export

## Requirements

- Node.js 20.19+ or 22.12+
- npm

## Run locally

```bash
npm install
npm run dev
mvn -f backend/pom.xml spring-boot:run                                  
            
```

Open the URL printed by Vite (normally http://localhost:5173).

## Production build

```bash
npm run build
npm run preview
mvn -f backend/pom.xml spring-boot:run                                  
            
```

## Features in this frontend demo

- Responsive dark UI
- Client-side navigation and role selection
- Local persistence for role, startup profile, offers and deal history
- PDF text extraction using PDF.js (up to the first 8 pages)
- Editable extracted startup information
- Five distinct demo investor personas
- Interactive Q&A conversation
- Offer creation, accept and decline actions
- Audience voting and feedback submission confirmation
- Host session pause/resume and investor turn controls
- Valuation, post-money and dilution calculations
- Deal history search/filter and CSV export
- Scorecard text export

## Important implementation notes

This is a frontend demo. Investor messages, AI personas, votes, audience counts, offer outcomes and host activity are simulated locally. The PDF reader extracts selectable text from a PDF; it does not perform LLM-based semantic extraction. The founder must review and edit the suggested fields.

No real-time multi-user sync or server-side validation is active until a backend is connected.

## Spring Boot integration

Copy `.env.example` to `.env` and update the URLs for your backend:

```env
VITE_API_BASE_URL=http://localhost:8080/api
VITE_WS_URL=ws://localhost:8080/ws
```

The `src/services/api.js` file contains example API methods for pitch creation, PDF upload, offers, counteroffers, scorecards and deal history. Adjust endpoint paths and request payloads to match your Spring Boot controllers.

`src/services/socket.js` is a minimal WebSocket scaffold. If the backend uses STOMP, install `@stomp/stompjs` and `sockjs-client` and replace the native WebSocket wrapper with a STOMP client.

## Demo data

The demo opens on the landing page. Choose a role to enter its workspace. Founder dashboard uses sample Northstar Health data so the UI is populated immediately. Upload a PDF to replace the sample startup details.
