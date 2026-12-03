package com.venturearena.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

public record AiExtractedFieldsRequest(
        String problemStatement,
        String proposedSolution,
        @DecimalMin(value = "0.00", message = "Market size must be non-negative")
        BigDecimal marketSize,
        @DecimalMin(value = "0.00", message = "Revenue must be non-negative")
        BigDecimal revenue,
        @DecimalMin(value = "0.01", message = "Funding requirement must be positive")
        BigDecimal fundingRequirement,
        @DecimalMin(value = "0.01", message = "Pre-money valuation must be positive")
        BigDecimal preMoneyValuation,
        String traction,
        String teamDetails
) {
}
