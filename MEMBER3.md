# Member 3 integration

This branch contains the PDF, investor persona, Azure AI and STOMP portion of the pitch arena. It starts from the practice Spring Boot scaffold because the shared repository was empty.

## Local configuration

Set these environment variables in the Spring Boot process:

- `AZURE_AI_ENDPOINT` — Azure OpenAI v1 base URL, for example `https://<resource>.openai.azure.com/openai/v1`. Use the model deployment's code sample to confirm the exact URL.
- `AZURE_AI_KEY` — deployment resource API key.
- `AZURE_AI_DEPLOYMENT` — deployment name, currently `gpt-4.1-mini` by default.

Do not commit the key. Build with JDK 25 using `./mvnw.cmd clean verify` in PowerShell.

## Routes

- `POST /api/member3/pdf/extract` accepts multipart `file` and returns extracted `text` and `pages`. Maximum 10 MB and 25 pages. Scanned image-only PDFs need OCR, which is outside PDFBox text extraction.
- `GET /api/member3/personas` lists five investor personas.
- `POST /api/member3/pitches/analyze` accepts `{"pitch":"..."}` and returns JSON with startup fields.
- `POST /api/member3/pitches/{pitchId}/investors/{personaId}/question` accepts `{"pitch":"...","conversation":"..."}`. It returns a question and broadcasts it on `/topic/pitches/{pitchId}/questions`.
- `POST /api/member3/pitches/{pitchId}/investors/{personaId}/assessment` accepts the same body and returns an assessment to the caller.
- STOMP connects at `/ws`.

The team lead can move these operations into the final pitch controller and save pitch text, questions and assessments through the shared data model. The assessment route needs role-based access before public deployment. The frontend should subscribe to the question topic after it has a pitch ID.
