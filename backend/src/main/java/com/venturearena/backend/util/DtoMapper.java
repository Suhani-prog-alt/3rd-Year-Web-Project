package com.venturearena.backend.util;

import com.venturearena.backend.dto.*;
import com.venturearena.backend.entity.*;
import com.venturearena.backend.service.FinancialCalculationService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DtoMapper {

    private final FinancialCalculationService financialCalculationService;

    public DtoMapper(FinancialCalculationService financialCalculationService) {
        this.financialCalculationService = financialCalculationService;
    }

    public PitchResponse toPitchResponse(Pitch pitch) {
        Startup startup = pitch.getStartup();
        BigDecimal impliedPostMoney = null;
        BigDecimal impliedEquity = null;

        if (pitch.getPreMoneyValuation() != null
                && pitch.getPreMoneyValuation().compareTo(BigDecimal.ZERO) > 0
                && pitch.getFundingRequirement() != null
                && pitch.getFundingRequirement().compareTo(BigDecimal.ZERO) > 0) {
            impliedPostMoney = financialCalculationService.calculatePostMoneyValuation(
                    pitch.getPreMoneyValuation(), pitch.getFundingRequirement());
            impliedEquity = financialCalculationService.calculateEquityPercentage(
                    pitch.getFundingRequirement(), impliedPostMoney);
        }

        return new PitchResponse(
                pitch.getId(),
                startup.getId(),
                startup.getStartupName(),
                startup.getIndustry(),
                startup.getDescription(),
                startup.getBusinessModel(),
                startup.getTargetMarket(),
                pitch.getProblemStatement(),
                pitch.getProposedSolution(),
                pitch.getMarketSize(),
                pitch.getRevenue(),
                pitch.getFundingRequirement(),
                pitch.getPreMoneyValuation(),
                impliedPostMoney,
                impliedEquity,
                pitch.getTraction(),
                pitch.getTeamDetails(),
                pitch.getExtractedText(),
                pitch.getStatus(),
                pitch.getCreatedAt(),
                pitch.getUpdatedAt()
        );
    }

    public InvestorPersonaResponse toInvestorPersonaResponse(InvestorPersona investor) {
        return new InvestorPersonaResponse(
                investor.getId(),
                investor.getName(),
                investor.getSpecialization(),
                investor.getPersonality(),
                investor.getEvaluationCriteria()
        );
    }

    public NegotiationSessionResponse toNegotiationSessionResponse(NegotiationSession session) {
        return new NegotiationSessionResponse(
                session.getId(),
                session.getPitch().getId(),
                session.getCurrentRound(),
                session.getCurrentInvestor() != null ? session.getCurrentInvestor().getId() : null,
                session.getCurrentInvestor() != null ? session.getCurrentInvestor().getName() : null,
                session.getStatus(),
                session.getStartedAt(),
                session.getCompletedAt()
        );
    }

    public NegotiationTurnResponse toNegotiationTurnResponse(NegotiationTurn turn) {
        return new NegotiationTurnResponse(
                turn.getId(),
                turn.getSession().getId(),
                turn.getInvestor().getId(),
                turn.getInvestor().getName(),
                turn.getQuestion(),
                turn.getFounderResponse(),
                turn.getTurnNumber(),
                turn.getCreatedAt()
        );
    }

    public OfferHistoryResponse toOfferHistoryResponse(OfferHistory history) {
        return new OfferHistoryResponse(
                history.getId(),
                history.getOffer().getId(),
                history.getPreviousTerms(),
                history.getNewTerms(),
                history.getAction(),
                history.getCreatedAt()
        );
    }

    public OfferResponse toOfferResponse(Offer offer, List<OfferHistory> historyList) {
        BigDecimal founderOwnership = financialCalculationService.calculateFounderOwnership(offer.getEquityPercentage());
        List<OfferHistoryResponse> historyDtos = historyList == null
                ? List.of()
                : historyList.stream().map(this::toOfferHistoryResponse).toList();

        return new OfferResponse(
                offer.getId(),
                offer.getPitch().getId(),
                offer.getInvestor().getId(),
                offer.getInvestor().getName(),
                offer.getInvestmentAmount(),
                offer.getPreMoneyValuation(),
                offer.getPostMoneyValuation(),
                offer.getEquityPercentage(),
                founderOwnership,
                offer.getRoyaltyPercentage(),
                offer.getRoyaltyCap(),
                offer.getRoyaltyDuration(),
                offer.getDeadline(),
                offer.getConditions(),
                offer.getStatus(),
                offer.getParentOffer() != null ? offer.getParentOffer().getId() : null,
                offer.getCreatedAt(),
                historyDtos
        );
    }

    public AudienceFeedbackResponse toAudienceFeedbackResponse(AudienceFeedback feedback) {
        return new AudienceFeedbackResponse(
                feedback.getId(),
                feedback.getPitch().getId(),
                feedback.getParticipantId(),
                feedback.getFeedback(),
                feedback.getModerationStatus(),
                feedback.getCreatedAt()
        );
    }

    /**
     * Converts an InvestorAssessment to a public-safe DTO.
     * privateFeedback is intentionally omitted to prevent leaking private investor notes.
     */
    public InvestorAssessmentResponse toPublicAssessmentResponse(InvestorAssessment assessment) {
        return new InvestorAssessmentResponse(
                assessment.getId(),
                assessment.getInvestor().getId(),
                assessment.getInvestor().getName(),
                assessment.getInvestor().getSpecialization(),
                assessment.getBusinessScore(),
                assessment.getMarketScore(),
                assessment.getFinancialScore(),
                assessment.getTechnologyScore(),
                assessment.getRiskScore(),
                assessment.getOverallScore(),
                assessment.getStrengths(),
                assessment.getWeaknesses()
        );
    }

    public AiAssessmentInternalResponse toInternalAssessmentResponse(InvestorAssessment assessment) {
        return new AiAssessmentInternalResponse(
                assessment.getId(),
                assessment.getInvestor().getId(),
                assessment.getInvestor().getName(),
                assessment.getInvestor().getSpecialization(),
                assessment.getBusinessScore(),
                assessment.getMarketScore(),
                assessment.getFinancialScore(),
                assessment.getTechnologyScore(),
                assessment.getRiskScore(),
                assessment.getOverallScore(),
                assessment.getStrengths(),
                assessment.getWeaknesses(),
                assessment.getPrivateFeedback()
        );
    }
}
