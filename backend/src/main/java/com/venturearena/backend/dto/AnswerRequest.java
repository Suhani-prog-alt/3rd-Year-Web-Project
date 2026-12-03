package com.venturearena.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record AnswerRequest(
        Long turnId,
        @NotBlank(message = "Founder response must not be blank")
        String founderResponse
) {
}
