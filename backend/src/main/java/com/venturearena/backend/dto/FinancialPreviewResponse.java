package com.venturearena.backend.dto;

import java.math.BigDecimal;

public record FinancialPreviewResponse(
        BigDecimal investmentAmount,
        BigDecimal preMoneyValuation,
        BigDecimal postMoneyValuation,
        BigDecimal equityPercentage,
        BigDecimal founderOwnershipPercentage,
        BigDecimal royaltyPayment,
        BigDecimal remainingRoyaltyCap,
        BigDecimal cappedTotalRoyaltyPayout
) {
}
