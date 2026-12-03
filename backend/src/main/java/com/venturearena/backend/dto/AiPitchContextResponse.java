package com.venturearena.backend.dto;

import java.util.List;

public record AiPitchContextResponse(
        PitchResponse pitch,
        NegotiationSessionResponse session,
        List<InvestorPersonaResponse> investors,
        List<NegotiationTurnResponse> turns,
        List<OfferResponse> offers
) {
}
