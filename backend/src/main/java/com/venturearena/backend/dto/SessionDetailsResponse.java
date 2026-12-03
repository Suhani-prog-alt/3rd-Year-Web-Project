package com.venturearena.backend.dto;

import java.util.List;

public record SessionDetailsResponse(
        NegotiationSessionResponse session,
        List<NegotiationTurnResponse> turns
) {
}
