package com.venturearena.backend.dto;

public record InvestorPersonaResponse(
        Long id,
        String name,
        String specialization,
        String personality,
        String evaluationCriteria
) {
}
