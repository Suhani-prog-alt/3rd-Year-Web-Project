package com.venturearena.backend.dto;

import com.venturearena.backend.enums.PitchState;
import java.time.LocalDateTime;

public record NegotiationSessionResponse(
        Long sessionId,
        Long pitchId,
        Integer currentRound,
        Long currentInvestorId,
        String currentInvestorName,
        PitchState status,
        LocalDateTime startedAt,
        LocalDateTime completedAt
) {
}
