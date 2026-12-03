package com.venturearena.backend.dto;

import java.math.BigDecimal;

public record FinancialPreviewRequest(
        BigDecimal investmentAmount,
        BigDecimal preMoneyValuation,
        BigDecimal equityPercentage,
        BigDecimal eligibleRevenue,
        BigDecimal royaltyPercentage,
        BigDecimal royaltyCap,
        BigDecimal totalRoyaltyPaidSoFar
) {
}
