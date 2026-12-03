package com.venturearena.backend.dto;

import java.util.List;

public record PitchHistoryResponse(
        Long pitchId,
        String startupName,
        NegotiationSessionResponse session,
        List<NegotiationTurnResponse> turns,
        List<OfferResponse> offers,
        List<OfferHistoryResponse> offerHistory,
        AudienceVoteSummaryResponse audienceVotes,
        List<AudienceFeedbackResponse> audienceFeedback
) {
}
