package com.venturearena.backend.dto;

import com.venturearena.backend.enums.ModerationStatus;
import java.time.LocalDateTime;

public record AudienceFeedbackResponse(
        Long id,
        Long pitchId,
        String participantId,
        String feedback,
        ModerationStatus moderationStatus,
        LocalDateTime createdAt
) {
}
