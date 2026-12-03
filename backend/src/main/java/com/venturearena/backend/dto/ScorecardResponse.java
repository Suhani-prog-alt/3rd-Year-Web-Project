package com.venturearena.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ScorecardResponse(
        Long scorecardId,
        Long pitchId,
        String assessmentStatus,
        BigDecimal overallScore,
        String finalSummary,
        LocalDateTime generatedAt,
        PitchResponse startupAndPitch,
        NegotiationSessionResponse negotiationSession,
        List<InvestorAssessmentResponse> investorAssessments,
        AudienceVoteSummaryResponse audienceVotes,
        List<AudienceFeedbackResponse> audienceFeedback,
        List<OfferResponse> offers,
        FinancialSummary financialSummary,
        List<NegotiationTurnResponse> negotiationTurns
) {
    public record FinancialSummary(
            BigDecimal requestedFunding,
            BigDecimal requestedPreMoneyValuation,
            BigDecimal requestedPostMoneyValuation,
            BigDecimal requestedEquityPercentage,
            BigDecimal acceptedInvestmentAmount,
            BigDecimal acceptedPreMoneyValuation,
            BigDecimal acceptedPostMoneyValuation,
            BigDecimal acceptedEquityPercentage,
            BigDecimal acceptedFounderOwnershipPercentage,
            BigDecimal acceptedRoyaltyPercentage,
            BigDecimal acceptedRoyaltyCap,
            BigDecimal estimatedAnnualRoyaltyAtCurrentRevenue
    ) {
    }
}
