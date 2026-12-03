package com.venturearena.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record InvestorAssessmentRequest(
        @NotNull(message = "Investor ID is required")
        Long investorId,

        @DecimalMin("0.00") @DecimalMax("10.00")
        BigDecimal businessScore,

        @DecimalMin("0.00") @DecimalMax("10.00")
        BigDecimal marketScore,

        @DecimalMin("0.00") @DecimalMax("10.00")
        BigDecimal financialScore,

        @DecimalMin("0.00") @DecimalMax("10.00")
        BigDecimal technologyScore,

        @DecimalMin("0.00") @DecimalMax("10.00")
        BigDecimal riskScore,

        @DecimalMin("0.00") @DecimalMax("10.00")
        BigDecimal overallScore,

        String strengths,
        String weaknesses,
        String privateFeedback
) {
}
