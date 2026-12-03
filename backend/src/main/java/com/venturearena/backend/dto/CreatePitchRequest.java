package com.venturearena.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreatePitchRequest(
        Long startupId,

        @Size(max = 200, message = "Startup name must not exceed 200 characters")
        String startupName,

        @Size(max = 150, message = "Industry must not exceed 150 characters")
        String industry,

        String description,
        String businessModel,
        String targetMarket,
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
