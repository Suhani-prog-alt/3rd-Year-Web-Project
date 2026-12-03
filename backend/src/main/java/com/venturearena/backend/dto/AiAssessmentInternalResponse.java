package com.venturearena.backend.dto;

import java.math.BigDecimal;

public record AiAssessmentInternalResponse(
        Long id,
        Long investorId,
        String investorName,
        String specialization,
        BigDecimal businessScore,
        BigDecimal marketScore,
        BigDecimal financialScore,
        BigDecimal technologyScore,
        BigDecimal riskScore,
        BigDecimal overallScore,
        String strengths,
        String weaknesses,
        String privateFeedback
) {
}
