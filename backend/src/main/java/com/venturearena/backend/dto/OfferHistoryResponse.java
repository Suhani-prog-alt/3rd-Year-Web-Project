package com.venturearena.backend.dto;

import com.venturearena.backend.enums.OfferAction;
import java.time.LocalDateTime;

public record OfferHistoryResponse(
        Long id,
        Long offerId,
        String previousTerms,
        String newTerms,
        OfferAction action,
        LocalDateTime createdAt
) {
}
