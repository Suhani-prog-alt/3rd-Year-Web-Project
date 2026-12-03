package com.venturearena.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateOfferRequest(
        @NotNull(message = "Investor ID is required")
        Long investorId,

        @NotNull(message = "Investment amount is required")
        @DecimalMin(value = "0.01", message = "Investment amount must be positive")
        BigDecimal investmentAmount,

        @DecimalMin(value = "0.01", message = "Pre-money valuation must be positive")
        BigDecimal preMoneyValuation,

        @DecimalMin(value = "0.0001", message = "Equity percentage must be positive")
        @DecimalMax(value = "100.0000", message = "Equity percentage cannot exceed 100")
        BigDecimal equityPercentage,

        @DecimalMin(value = "0.0000", message = "Royalty percentage must be non-negative")
        @DecimalMax(value = "100.0000", message = "Royalty percentage cannot exceed 100")
        BigDecimal royaltyPercentage,

        @DecimalMin(value = "0.00", message = "Royalty cap must be non-negative")
        BigDecimal royaltyCap,

        String royaltyDuration,

        @NotNull(message = "Offer deadline is required")
        LocalDateTime deadline,

        String conditions
) {
}
