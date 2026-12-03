package com.venturearena.backend.dto;

import com.venturearena.backend.enums.PitchState;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PitchResponse(
        Long id,
        Long startupId,
        String startupName,
        String industry,
        String description,
        String businessModel,
        String targetMarket,
        String problemStatement,
        String proposedSolution,
        BigDecimal marketSize,
        BigDecimal revenue,
        BigDecimal fundingRequirement,
        BigDecimal preMoneyValuation,
        BigDecimal impliedPostMoneyValuation,
        BigDecimal impliedEquityPercentage,
        String traction,
        String teamDetails,
        String extractedText,
        PitchState status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
