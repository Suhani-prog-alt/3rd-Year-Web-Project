package com.venturearena.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AudienceFeedbackRequest(
        @NotBlank(message = "Participant ID is required")
        @Size(max = 100, message = "Participant ID must not exceed 100 characters")
        String participantId,

        @NotBlank(message = "Feedback content must not be blank")
        @Size(max = 2000, message = "Feedback must not exceed 2000 characters")
        String feedback
) {
}
