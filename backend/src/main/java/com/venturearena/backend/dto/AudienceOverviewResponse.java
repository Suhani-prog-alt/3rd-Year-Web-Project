package com.venturearena.backend.dto;

import java.util.List;

public record AudienceOverviewResponse(
        AudienceVoteSummaryResponse voteSummary,
        List<AudienceFeedbackResponse> feedback
) {
}
