package com.venturearena.backend.dto;

import java.time.LocalDateTime;

public record NegotiationTurnResponse(
        Long id,
        Long sessionId,
        Long investorId,
        String investorName,
        String question,
        String founderResponse,
        Integer turnNumber,
        LocalDateTime createdAt
) {
}
