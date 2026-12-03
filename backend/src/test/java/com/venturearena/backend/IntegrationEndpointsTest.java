package com.venturearena.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class IntegrationEndpointsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Frontend integration APIs: health, investors list, financial preview, session, turns, and audience overview")
    void shouldServeFrontendIntegrationApis() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.demoMode").value(false))
                .andExpect(jsonPath("$.aiEngineConnected").value(false))
                .andExpect(jsonPath("$.aiEngineMode").value("MOCK_FALLBACK"));

        // Protected endpoints enforce X-User-Role when demoMode=false
        mockMvc.perform(get("/api/investors"))
                .andExpect(status().isForbidden());

        MvcResult investorsRes = mockMvc.perform(get("/api/investors")
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andReturn();
        long investor1Id = objectMapper.readTree(investorsRes.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        mockMvc.perform(post("/api/finance/calculate")
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "investmentAmount": 10000000,
                                  "preMoneyValuation": 40000000,
                                  "eligibleRevenue": 2000000,
                                  "royaltyPercentage": 5,
                                  "royaltyCap": 1500000,
                                  "totalRoyaltyPaidSoFar": 1450000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postMoneyValuation").value(50000000.00))
                .andExpect(jsonPath("$.equityPercentage").value(20.0000))
                .andExpect(jsonPath("$.founderOwnershipPercentage").value(80.0000))
                .andExpect(jsonPath("$.royaltyPayment").value(100000.00))
                .andExpect(jsonPath("$.cappedTotalRoyaltyPayout").value(1500000.00))
                .andExpect(jsonPath("$.remainingRoyaltyCap").value(0.00));

        MvcResult createRes = mockMvc.perform(post("/api/pitches")
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startupName": "MedBridge",
                                  "problemStatement": "Rural diagnostic delays",
                                  "proposedSolution": "AI triage + portable lab",
                                  "fundingRequirement": 10000000,
                                  "preMoneyValuation": 40000000
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long pitchId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/pitches/{id}/start", pitchId).header("X-User-Role", "HOST"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/pitches/{id}/questions", pitchId)
                        .header("X-User-Role", "INVESTOR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"investorId\":" + investor1Id + ",\"question\":\"What is your clinic onboarding time?\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/pitches/{id}/session", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.status").value("NEGOTIATION_ACTIVE"))
                .andExpect(jsonPath("$.turns", hasSize(1)));

        mockMvc.perform(get("/api/pitches/{id}/turns", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(post("/api/pitches/{id}/audience-votes", pitchId)
                        .header("X-User-Role", "AUDIENCE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participantId\":\"aud-1\",\"vote\":\"INVEST\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/pitches/{id}/audience", pitchId)
                        .header("X-User-Role", "AUDIENCE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteSummary.investCount").value(1))
                .andExpect(jsonPath("$.feedback", hasSize(0)));
    }

    @Test
    @DisplayName("AI Engineering integration APIs: context pull, extracted-fields push, batch assessments, and role isolation")
    void shouldServeAiEngineeringIntegrationApisWithPrivacyGuards() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/pitches")
                        .header("X-User-Role", "FOUNDER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startupName": "VoltFlow",
                                  "fundingRequirement": 5000000,
                                  "preMoneyValuation": 20000000
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long pitchId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Audience cannot pull AI context
        mockMvc.perform(get("/api/ai/pitches/{id}/context", pitchId)
                        .header("X-User-Role", "AUDIENCE"))
                .andExpect(status().isForbidden());

        // AI_ENGINE pulls context
        MvcResult ctxRes = mockMvc.perform(get("/api/ai/pitches/{id}/context", pitchId)
                        .header("X-User-Role", "AI_ENGINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pitch.startupName").value("VoltFlow"))
                .andExpect(jsonPath("$.investors", hasSize(5)))
                .andReturn();

        JsonNode investors = objectMapper.readTree(ctxRes.getResponse().getContentAsString()).get("investors");
        long inv1 = investors.get(0).get("id").asLong();
        long inv2 = investors.get(1).get("id").asLong();

        // AI_ENGINE pushes structured fields extracted from PDF
        mockMvc.perform(post("/api/ai/pitches/{id}/extracted-fields", pitchId)
                        .header("X-User-Role", "AI_ENGINE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "problemStatement": "EV charging grid congestion",
                                  "proposedSolution": "Dynamic battery-buffered fast chargers",
                                  "revenue": 1500000,
                                  "traction": "14 charging hubs live"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.problemStatement").value("EV charging grid congestion"))
                .andExpect(jsonPath("$.traction").value("14 charging hubs live"));

        // AI_ENGINE pushes batch assessments
        mockMvc.perform(post("/api/ai/pitches/{id}/assessments/batch", pitchId)
                        .header("X-User-Role", "AI_ENGINE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [
                                  {
                                    "investorId": %d,
                                    "businessScore": 8.0,
                                    "marketScore": 9.0,
                                    "financialScore": 7.5,
                                    "technologyScore": 8.5,
                                    "riskScore": 7.0,
                                    "strengths": "Strong hardware moat",
                                    "weaknesses": "Capex heavy",
                                    "privateFeedback": "CONFIDENTIAL_AI_MEMO_1"
                                  },
                                  {
                                    "investorId": %d,
                                    "businessScore": 8.5,
                                    "marketScore": 8.5,
                                    "financialScore": 8.5,
                                    "technologyScore": 8.0,
                                    "riskScore": 7.5,
                                    "strengths": "Clear unit payback",
                                    "weaknesses": "Utility approvals",
                                    "privateFeedback": "CONFIDENTIAL_AI_MEMO_2"
                                  }
                                ]
                                """.formatted(inv1, inv2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(2)));

        // Founder and Audience cannot read internal assessments (which contain privateFeedback)
        mockMvc.perform(get("/api/ai/pitches/{id}/assessments", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ai/pitches/{id}/assessments", pitchId)
                        .header("X-User-Role", "AUDIENCE"))
                .andExpect(status().isForbidden());

        // AI_ENGINE can read internal assessments
        mockMvc.perform(get("/api/ai/pitches/{id}/assessments", pitchId)
                        .header("X-User-Role", "AI_ENGINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].privateFeedback").value("CONFIDENTIAL_AI_MEMO_1"));

        // Public scorecard never leaks privateFeedback
        MvcResult scorecardRes = mockMvc.perform(get("/api/pitches/{id}/scorecard", pitchId)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentStatus").value("PARTIAL_AI_ASSESSMENT"))
                .andExpect(jsonPath("$.overallScore").value(8.10))
                .andReturn();
        assertFalse(scorecardRes.getResponse().getContentAsString().contains("CONFIDENTIAL_AI_MEMO"));
    }

    @Test
    @DisplayName("Frontend /api/pitches/upload without pitchId auto-creates a draft pitch and extracts PDF text")
    void shouldSupportFrontendUploadWithoutPitchId() throws Exception {
        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Problem: Preventive screening is fragmented");
                cs.endText();
            }
            doc.save(out);
            pdfBytes = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile("file", "northstar-deck.pdf", "application/pdf", pdfBytes);
        mockMvc.perform(multipart("/api/pitches/upload").file(file)
                        .header("X-User-Role", "FOUNDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pitchId").isNumber())
                .andExpect(jsonPath("$.extractedText", containsString("Preventive screening")))
                .andExpect(jsonPath("$.status").value("PITCH_UPLOADED"));
    }

    @Test
    @DisplayName("Member 3 AI compatibility routes: personas, pdf extract, analyze, question generation, and host assess")
    void shouldSupportMember3AiCompatibilityRoutes() throws Exception {
        mockMvc.perform(get("/api/member3/personas")
                        .header("X-User-Role", "AI_ENGINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Problem: High logistics waste");
                cs.endText();
            }
            doc.save(out);
            pdfBytes = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile("file", "deck.pdf", "application/pdf", pdfBytes);
        mockMvc.perform(multipart("/api/member3/pdf/extract").file(file)
                        .header("X-User-Role", "AI_ENGINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pages").value(1))
                .andExpect(jsonPath("$.text", containsString("High logistics waste")));

        mockMvc.perform(post("/api/member3/pitches/analyze")
                        .header("X-User-Role", "AI_ENGINE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pitch\":\"Problem: Cold chain spoilage\\nSolution: IoT trackers\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.problemStatement").value("Cold chain spoilage"))
                .andExpect(jsonPath("$.proposedSolution").value("IoT trackers"));

        mockMvc.perform(post("/api/member3/pitches/{pitchId}/investors/{personaId}/question", 99L, "1")
                        .header("X-User-Role", "AI_ENGINE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pitch\":\"Cold chain IoT startup asking 1 Cr\",\"conversation\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pitchId").value("99"))
                .andExpect(jsonPath("$.personaName").isNotEmpty())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
}
