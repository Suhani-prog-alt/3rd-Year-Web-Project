package com.venturearena.backend.dto;

import com.venturearena.backend.enums.VoteType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AudienceVoteRequest(
        @NotBlank(message = "Participant ID is required")
        @Size(max = 100, message = "Participant ID must not exceed 100 characters")
        String participantId,

        @NotNull(message = "Vote is required")
        VoteType vote
) {
}
