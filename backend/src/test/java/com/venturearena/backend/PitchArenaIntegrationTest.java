package com.venturearena.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.venturearena.backend.entity.Offer;
import com.venturearena.backend.repository.OfferRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PitchArenaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OfferRepository offerRepository;

    @Test
    @DisplayName("Full E2E flow: pitch creation, PDF upload, update, negotiation turns, offers, counteroffer, acceptance, audience, and scorecard")
    void shouldExecuteCompletePitchArenaLifecycle() throws Exception {
        // 1. Create pitch
        String createPayload = """
                {
                  "startupName": "FinPulse AI",
                  "industry": "FinTech",
                  "description": "Automated GST and cashflow underwriting for MSMEs",
                  "businessModel": "B2B SaaS + transaction fee",
                  "targetMarket": "Indian SMBs",
                  "problemStatement": "MSMEs lack instant credit scoring",
                  "proposedSolution": "Real-time invoice intelligence engine",
                  "marketSize": 50000000000,
                  "revenue": 2000000,
                  "fundingRequirement": 10000000,
                  "preMoneyValuation": 40000000,
                  "traction": "120 paying SMEs",
                  "teamDetails": "2 ex-Razorpay engineers"
                }
                """;

        MvcResult createRes = mockMvc.perform(post("/api/pitches")
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startupName").value("FinPulse AI"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.impliedPostMoneyValuation").value(50000000.00))
                .andExpect(jsonPath("$.impliedEquityPercentage").value(20.0000))
                .andReturn();

        long pitchId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/pitches")
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(pitchId));

        // 2. Upload PDF and extract text using PDFBox
        byte[] pdfBytes = createSamplePdfBytes("FinPulse AI Pitch Deck\nProblem: Cashflow gap in MSMEs\nTraction: 120 active clients");
        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "pitch-deck.pdf", "application/pdf", pdfBytes);

        mockMvc.perform(multipart("/api/pitches/{id}/upload", pitchId)
                        .file(pdfFile)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pitchId").value(pitchId))
                .andExpect(jsonPath("$.pageCount").value(1))
                .andExpect(jsonPath("$.extractedText", containsString("FinPulse AI Pitch Deck")))
                .andExpect(jsonPath("$.status").value("PITCH_UPLOADED"));

        // 3. Update pitch details -> transitions PITCH_UPLOADED -> PITCH_REVIEW
        String updatePayload = """
                {
                  "traction": "150 paying SMEs, 18% MoM growth"
                }
                """;
        mockMvc.perform(put("/api/pitches/{id}", pitchId)
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.traction").value("150 paying SMEs, 18% MoM growth"))
                .andExpect(jsonPath("$.status").value("PITCH_REVIEW"));

        // 4. Retrieve 5 investors
        MvcResult investorsRes = mockMvc.perform(get("/api/pitches/{id}/investors", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andReturn();

        JsonNode investorsJson = objectMapper.readTree(investorsRes.getResponse().getContentAsString());
        long investor1Id = investorsJson.get(0).get("id").asLong();
        long investor2Id = investorsJson.get(1).get("id").asLong();

        // 5. Start negotiation
        mockMvc.perform(post("/api/pitches/{id}/start", pitchId)
                        .header("X-User-Role", "HOST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEGOTIATION_ACTIVE"))
                .andExpect(jsonPath("$.currentRound").value(1))
                .andExpect(jsonPath("$.currentInvestorId").value(investor1Id));

        // 6. Enforce single active investor turn: out-of-turn investor rejected
        mockMvc.perform(post("/api/pitches/{id}/questions", pitchId)
                        .header("X-User-Role", "INVESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"investorId\":" + investor2Id + ",\"question\":\"Out of turn?\"}"))
                .andExpect(status().isConflict());

        // Active investor submits question 1
        mockMvc.perform(post("/api/pitches/{id}/questions", pitchId)
                        .header("X-User-Role", "INVESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"investorId\":" + investor1Id + ",\"question\":\"What is your net dollar retention?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.turnNumber").value(1));

        // Cannot submit another question before founder answers
        mockMvc.perform(post("/api/pitches/{id}/questions", pitchId)
                        .header("X-User-Role", "INVESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"investorId\":" + investor1Id + ",\"question\":\"Second question?\"}"))
                .andExpect(status().isConflict());

        // Founder submits answer -> rotates active investor to investor 2
        mockMvc.perform(post("/api/pitches/{id}/answers", pitchId)
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"founderResponse\":\"Our net dollar retention is 118%.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.founderResponse").value("Our net dollar retention is 118%."));

        // Investor 2 can now ask question 2
        mockMvc.perform(post("/api/pitches/{id}/questions", pitchId)
                        .header("X-User-Role", "AI_ENGINE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"investorId\":" + investor2Id + ",\"question\":\"How do you handle RBI compliance?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.turnNumber").value(2));

        // 7. Audience cannot create offers (role check)
        String futureDeadline = LocalDateTime.now().plusDays(2).toString();
        String offerPayload = """
                {
                  "investorId": %d,
                  "investmentAmount": 10000000,
                  "preMoneyValuation": 40000000,
                  "royaltyPercentage": 5,
                  "royaltyCap": 15000000,
                  "royaltyDuration": "24 months",
                  "deadline": "%s",
                  "conditions": "Quarterly audited reporting"
                }
                """.formatted(investor1Id, futureDeadline);

        mockMvc.perform(post("/api/pitches/{id}/offers", pitchId)
                        .header("X-User-Role", "AUDIENCE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(offerPayload))
                .andExpect(status().isForbidden());

        // Investor creates valid offer
        MvcResult offerRes = mockMvc.perform(post("/api/pitches/{id}/offers", pitchId)
                        .header("X-User-Role", "INVESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(offerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.postMoneyValuation").value(50000000.00))
                .andExpect(jsonPath("$.equityPercentage").value(20.0000))
                .andExpect(jsonPath("$.founderOwnershipPercentage").value(80.0000))
                .andReturn();

        long offerId = objectMapper.readTree(offerRes.getResponse().getContentAsString()).get("id").asLong();

        // 8. Submit counteroffer
        String counterPayload = """
                {
                  "investmentAmount": 10000000,
                  "preMoneyValuation": 50000000,
                  "royaltyPercentage": 2.5,
                  "royaltyCap": 12000000,
                  "royaltyDuration": "18 months",
                  "deadline": "%s",
                  "conditions": "Board observer seat"
                }
                """.formatted(futureDeadline);

        MvcResult counterRes = mockMvc.perform(post("/api/offers/{id}/counter", offerId)
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(counterPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentOfferId").value(offerId))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.postMoneyValuation").value(60000000.00))
                .andReturn();

        long counterOfferId = objectMapper.readTree(counterRes.getResponse().getContentAsString()).get("id").asLong();

        // Superseded parent offer cannot be accepted
        mockMvc.perform(post("/api/offers/{id}/accept", offerId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isConflict());

        // Accept counteroffer
        mockMvc.perform(post("/api/offers/{id}/accept", counterOfferId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // Duplicate acceptance must fail
        mockMvc.perform(post("/api/offers/{id}/accept", counterOfferId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isConflict());

        // 9. Audience votes and feedback
        mockMvc.perform(post("/api/pitches/{id}/audience-votes", pitchId)
                        .header("X-User-Role", "AUDIENCE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participantId\":\"user-101\",\"vote\":\"INVEST\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVotes").value(1))
                .andExpect(jsonPath("$.investCount").value(1));

        mockMvc.perform(post("/api/pitches/{id}/feedback", pitchId)
                        .header("X-User-Role", "AUDIENCE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participantId\":\"user-101\",\"feedback\":\"Strong MSME moat!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"));

        // 10. Scorecard generation before AI assessments -> reports PENDING_AI_ASSESSMENT (never fabricates scores)
        mockMvc.perform(get("/api/pitches/{id}/scorecard", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentStatus").value("PENDING_AI_ASSESSMENT"))
                .andExpect(jsonPath("$.overallScore").value(nullValue()))
                .andExpect(jsonPath("$.financialSummary.acceptedInvestmentAmount").value(10000000.00))
                .andExpect(jsonPath("$.financialSummary.estimatedAnnualRoyaltyAtCurrentRevenue").value(50000.00))
                .andExpect(jsonPath("$.audienceVotes.investCount").value(1));

        // Submit an AI assessment with privateFeedback and verify privateFeedback is NOT exposed in public scorecard
        String assessmentPayload = """
                {
                  "investorId": %d,
                  "businessScore": 8.5,
                  "marketScore": 9.0,
                  "financialScore": 8.0,
                  "technologyScore": 8.5,
                  "riskScore": 7.5,
                  "strengths": "High retention",
                  "weaknesses": "Regulatory cycle",
                  "privateFeedback": "TOP_SECRET_INVESTOR_NOTE"
                }
                """.formatted(investor1Id);

        mockMvc.perform(post("/api/pitches/{id}/assessments", pitchId)
                        .header("X-User-Role", "AI_ENGINE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assessmentPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overallScore").value(8.30));

        MvcResult scorecardRes = mockMvc.perform(get("/api/pitches/{id}/scorecard", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentStatus").value("PARTIAL_AI_ASSESSMENT"))
                .andExpect(jsonPath("$.overallScore").value(8.30))
                .andReturn();

        assertFalse(scorecardRes.getResponse().getContentAsString().contains("TOP_SECRET_INVESTOR_NOTE"),
                "Private investor feedback must never be exposed in public scorecard");

        // 11. Complete history and offers list endpoints
        mockMvc.perform(get("/api/pitches/{id}/offers", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/pitches/{id}/history", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turns", hasSize(2)))
                .andExpect(jsonPath("$.offers", hasSize(2)))
                .andExpect(jsonPath("$.offerHistory", hasSize(4)));
    }

    @Test
    @DisplayName("Rejects expired offer acceptance and rejected offer acceptance")
    void shouldPreventAcceptingExpiredOrRejectedOffer() throws Exception {
        long pitchId = createReadyPitch();
        long investorId = getFirstInvestorId(pitchId);

        mockMvc.perform(post("/api/pitches/{id}/start", pitchId)
                        .header("X-User-Role", "HOST"))
                .andExpect(status().isOk());

        String futureDeadline = LocalDateTime.now().plusDays(1).toString();
        MvcResult offerRes1 = mockMvc.perform(post("/api/pitches/{id}/offers", pitchId)
                        .header("X-User-Role", "INVESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "investorId": %d,
                                  "investmentAmount": 5000000,
                                  "preMoneyValuation": 20000000,
                                  "deadline": "%s"
                                }
                                """.formatted(investorId, futureDeadline)))
                .andExpect(status().isCreated())
                .andReturn();
        long offerId1 = objectMapper.readTree(offerRes1.getResponse().getContentAsString()).get("id").asLong();

        // Reject offer 1 then attempt to accept it
        mockMvc.perform(post("/api/offers/{id}/reject", offerId1)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(post("/api/offers/{id}/accept", offerId1)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isConflict());

        // Host advances session back to NEGOTIATION_ACTIVE and creates an offer whose deadline then expires
        mockMvc.perform(post("/api/pitches/{id}/advance", pitchId)
                        .header("X-User-Role", "HOST"))
                .andExpect(status().isOk());

        MvcResult offerRes2 = mockMvc.perform(post("/api/pitches/{id}/offers", pitchId)
                        .header("X-User-Role", "INVESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "investorId": %d,
                                  "investmentAmount": 5000000,
                                  "preMoneyValuation": 25000000,
                                  "deadline": "%s"
                                }
                                """.formatted(investorId, futureDeadline)))
                .andExpect(status().isCreated())
                .andReturn();
        long offerId2 = objectMapper.readTree(offerRes2.getResponse().getContentAsString()).get("id").asLong();

        Offer offer2 = offerRepository.findById(offerId2).orElseThrow();
        offer2.setDeadline(LocalDateTime.now().minusMinutes(10));
        offerRepository.save(offer2);

        mockMvc.perform(post("/api/offers/{id}/accept", offerId2)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Validates invalid PDF upload and negative financial inputs")
    void shouldRejectInvalidPdfAndInvalidFinancialPayload() throws Exception {
        long pitchId = createReadyPitch();

        MockMultipartFile nonPdf = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "not a pdf".getBytes());

        mockMvc.perform(multipart("/api/pitches/{id}/upload", pitchId)
                        .file(nonPdf)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/pitches")
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startupName": "BadMath",
                                  "fundingRequirement": -100,
                                  "preMoneyValuation": 0
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private long createReadyPitch() throws Exception {
        MvcResult res = mockMvc.perform(post("/api/pitches")
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startupName": "GreenGrid",
                                  "problemStatement": "Solar grid losses",
                                  "proposedSolution": "AI microgrid balancer",
                                  "fundingRequirement": 5000000,
                                  "preMoneyValuation": 20000000
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long getFirstInvestorId(long pitchId) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/pitches/{id}/investors", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get(0).get("id").asLong();
    }

    private byte[] createSamplePdfBytes(String text) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                for (String line : text.split("\\n")) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -18);
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
