package com.venturearena.backend.dto;

import jakarta.validation.constraints.NotNull;

public record QuestionRequest(
        @NotNull(message = "Investor ID is required")
        Long investorId,
        String question
) {
}
