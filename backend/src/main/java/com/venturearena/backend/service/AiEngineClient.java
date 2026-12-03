package com.venturearena.backend.service;

import com.venturearena.backend.dto.InvestorAssessmentRequest;
import com.venturearena.backend.entity.InvestorPersona;
import com.venturearena.backend.entity.NegotiationTurn;
import com.venturearena.backend.entity.Pitch;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Integration boundary for Member 3 (AI Engine).
 * Implement a @Primary Spring @Service bean of this interface to connect LLM-backed
 * PDF field extraction, investor question generation, and investor assessments.
 */
public interface AiEngineClient {

    /**
     * Extracts structured pitch fields from raw PDF text.
     * Implementations must not fabricate missing financial numbers or metrics.
     */
    Map<String, String> extractStructuredFields(String rawPdfText);

    /**
     * Generates a contextual investor question based on pitch and prior Q&A turns.
     */
    String generateInvestorQuestion(Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history);

    /**
     * Generates an investor assessment for a pitch, or empty if AI assessment is not yet available.
     */
    Optional<InvestorAssessmentRequest> generateAssessment(
            Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history);

    /**
     * Returns true if backed by a live AI/LLM engine, false if using the fallback mock implementation.
     */
    boolean isLiveAiConnected();
}
