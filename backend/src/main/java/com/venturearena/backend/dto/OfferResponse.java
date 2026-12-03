package com.venturearena.backend.dto;

import com.venturearena.backend.enums.OfferStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OfferResponse(
        Long id,
        Long pitchId,
        Long investorId,
        String investorName,
        BigDecimal investmentAmount,
        BigDecimal preMoneyValuation,
        BigDecimal postMoneyValuation,
        BigDecimal equityPercentage,
        BigDecimal founderOwnershipPercentage,
        BigDecimal royaltyPercentage,
        BigDecimal royaltyCap,
        String royaltyDuration,
        LocalDateTime deadline,
        String conditions,
        OfferStatus status,
        Long parentOfferId,
        LocalDateTime createdAt,
        List<OfferHistoryResponse> history
) {
}
