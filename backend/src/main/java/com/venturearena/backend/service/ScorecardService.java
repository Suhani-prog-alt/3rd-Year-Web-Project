package com.venturearena.backend.service;

import com.venturearena.backend.dto.*;
import com.venturearena.backend.entity.*;
import com.venturearena.backend.enums.ModerationStatus;
import com.venturearena.backend.enums.OfferStatus;
import com.venturearena.backend.exception.ResourceNotFoundException;
import com.venturearena.backend.repository.*;
import com.venturearena.backend.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ScorecardService {

    private final PitchRepository pitchRepository;
    private final NegotiationSessionRepository sessionRepository;
    private final NegotiationTurnRepository turnRepository;
    private final OfferRepository offerRepository;
    private final OfferHistoryRepository offerHistoryRepository;
    private final InvestorAssessmentRepository assessmentRepository;
    private final InvestorPersonaRepository investorPersonaRepository;
    private final AudienceFeedbackRepository feedbackRepository;
    private final ScorecardRepository scorecardRepository;
    private final AudienceService audienceService;
    private final FinancialCalculationService financialCalculationService;
    private final AiEngineClient aiEngineClient;
    private final DtoMapper dtoMapper;

    public ScorecardService(
            PitchRepository pitchRepository,
            NegotiationSessionRepository sessionRepository,
            NegotiationTurnRepository turnRepository,
            OfferRepository offerRepository,
            OfferHistoryRepository offerHistoryRepository,
            InvestorAssessmentRepository assessmentRepository,
            InvestorPersonaRepository investorPersonaRepository,
            AudienceFeedbackRepository feedbackRepository,
            ScorecardRepository scorecardRepository,
            AudienceService audienceService,
            FinancialCalculationService financialCalculationService,
            AiEngineClient aiEngineClient,
            DtoMapper dtoMapper) {
        this.pitchRepository = pitchRepository;
        this.sessionRepository = sessionRepository;
        this.turnRepository = turnRepository;
        this.offerRepository = offerRepository;
        this.offerHistoryRepository = offerHistoryRepository;
        this.assessmentRepository = assessmentRepository;
        this.investorPersonaRepository = investorPersonaRepository;
        this.feedbackRepository = feedbackRepository;
        this.scorecardRepository = scorecardRepository;
        this.audienceService = audienceService;
        this.financialCalculationService = financialCalculationService;
        this.aiEngineClient = aiEngineClient;
        this.dtoMapper = dtoMapper;
    }

    /**
     * Allows Member 3 (AI Engine) or Investor integration to persist real investor assessments.
     * Private feedback is stored safely and never exposed publicly in Scorecard or WebSocket broadcasts.
     */
    @Transactional
    public InvestorAssessmentResponse saveAssessment(Long pitchId, InvestorAssessmentRequest request) {
        Pitch pitch = pitchRepository.findById(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));
        InvestorPersona investor = investorPersonaRepository.findById(request.investorId())
                .orElseThrow(() -> new ResourceNotFoundException("Investor not found with id: " + request.investorId()));

        InvestorAssessment assessment = assessmentRepository.findByPitchIdAndInvestorId(pitchId, investor.getId())
                .orElseGet(() -> {
                    InvestorAssessment a = new InvestorAssessment();
                    a.setPitch(pitch);
                    a.setInvestor(investor);
                    return a;
                });

        assessment.setBusinessScore(request.businessScore());
        assessment.setMarketScore(request.marketScore());
        assessment.setFinancialScore(request.financialScore());
        assessment.setTechnologyScore(request.technologyScore());
        assessment.setRiskScore(request.riskScore());

        BigDecimal computedOverall = request.overallScore();
        if (computedOverall == null) {
            computedOverall = averageNonNullScores(
                    request.businessScore(),
                    request.marketScore(),
                    request.financialScore(),
                    request.technologyScore(),
                    request.riskScore()
            );
        }
        assessment.setOverallScore(computedOverall);
        assessment.setStrengths(request.strengths());
        assessment.setWeaknesses(request.weaknesses());
        assessment.setPrivateFeedback(request.privateFeedback());

        InvestorAssessment saved = assessmentRepository.save(assessment);
        return dtoMapper.toPublicAssessmentResponse(saved);
    }

    @Transactional
    public List<InvestorAssessmentResponse> saveBatchAssessments(
            Long pitchId, List<InvestorAssessmentRequest> requests) {
        return requests.stream()
                .map(req -> saveAssessment(pitchId, req))
                .toList();
    }

    /**
     * Triggers AI assessment generation (via AzurePitchAiService / external AI) for one or all 5 investors
     * and persists results through the shared InvestorAssessment model without fabricating scores when AI is offline.
     */
    @Transactional
    public List<InvestorAssessmentResponse> generateAndPersistAiAssessments(Long pitchId, Long investorId) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));
        List<NegotiationTurn> turns = turnRepository.findByPitchIdOrderByTurnNumberAsc(pitchId);

        List<InvestorPersona> targets;
        if (investorId != null) {
            InvestorPersona single = investorPersonaRepository.findById(investorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Investor not found with id: " + investorId));
            targets = List.of(single);
        } else {
            targets = investorPersonaRepository.findAll(
                    org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "id"));
        }

        List<InvestorAssessmentResponse> saved = new java.util.ArrayList<>();
        for (InvestorPersona persona : targets) {
            aiEngineClient.generateAssessment(pitch, persona, turns)
                    .map(req -> saveAssessment(pitchId, req))
                    .ifPresent(saved::add);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<AiAssessmentInternalResponse> getInternalAssessments(Long pitchId) {
        if (!pitchRepository.existsById(pitchId)) {
            throw new ResourceNotFoundException("Pitch not found with id: " + pitchId);
        }
        return assessmentRepository.findByPitchIdWithInvestor(pitchId).stream()
                .map(dtoMapper::toInternalAssessmentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AiPitchContextResponse getAiPitchContext(Long pitchId) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId).orElse(null);
        List<NegotiationTurn> turns = turnRepository.findByPitchIdOrderByTurnNumberAsc(pitchId);
        List<Offer> offers = offerRepository.findByPitchIdOrderByCreatedAtAsc(pitchId);
        List<OfferHistory> allHistory = offerHistoryRepository.findByPitchIdOrderByCreatedAtAsc(pitchId);
        Map<Long, List<OfferHistory>> historyByOfferId = allHistory.stream()
                .collect(Collectors.groupingBy(h -> h.getOffer().getId()));

        List<InvestorPersonaResponse> investors = investorPersonaRepository
                .findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "id"))
                .stream()
                .map(dtoMapper::toInvestorPersonaResponse)
                .toList();

        return new AiPitchContextResponse(
                dtoMapper.toPitchResponse(pitch),
                session != null ? dtoMapper.toNegotiationSessionResponse(session) : null,
                investors,
                turns.stream().map(dtoMapper::toNegotiationTurnResponse).toList(),
                offers.stream()
                        .map(o -> dtoMapper.toOfferResponse(o, historyByOfferId.getOrDefault(o.getId(), List.of())))
                        .toList()
        );
    }

    @Transactional
    public ScorecardResponse generateOrRetrieveScorecard(Long pitchId) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId).orElse(null);
        List<NegotiationTurn> turns = turnRepository.findByPitchIdOrderByTurnNumberAsc(pitchId);
        List<Offer> offers = offerRepository.findByPitchIdOrderByCreatedAtAsc(pitchId);
        List<OfferHistory> allHistory = offerHistoryRepository.findByPitchIdOrderByCreatedAtAsc(pitchId);
        List<InvestorAssessment> assessments = assessmentRepository.findByPitchIdWithInvestor(pitchId);
        List<AudienceFeedback> approvedFeedback = feedbackRepository
                .findByPitchIdAndModerationStatusOrderByCreatedAtDesc(pitchId, ModerationStatus.APPROVED);
        AudienceVoteSummaryResponse voteSummary = audienceService.getVoteSummary(pitchId, null, null);

        Map<Long, List<OfferHistory>> historyByOfferId = allHistory.stream()
                .collect(Collectors.groupingBy(h -> h.getOffer().getId()));

        List<OfferResponse> offerDtos = offers.stream()
                .map(o -> dtoMapper.toOfferResponse(o, historyByOfferId.getOrDefault(o.getId(), List.of())))
                .toList();

        List<InvestorAssessmentResponse> assessmentDtos = assessments.stream()
                .map(dtoMapper::toPublicAssessmentResponse)
                .toList();

        String assessmentStatus;
        BigDecimal overallScore = null;
        if (assessments.isEmpty()) {
            assessmentStatus = "PENDING_AI_ASSESSMENT";
        } else {
            assessmentStatus = assessments.size() >= 5 ? "COMPLETE" : "PARTIAL_AI_ASSESSMENT";
            overallScore = averageAssessmentOverallScores(assessments);
        }

        ScorecardResponse.FinancialSummary financialSummary = buildFinancialSummary(pitch, offers);
        String finalSummary = buildFactualSummary(pitch, offers, assessments, voteSummary, assessmentStatus);

        Scorecard scorecard = scorecardRepository.findByPitchId(pitchId).orElseGet(() -> {
            Scorecard sc = new Scorecard();
            sc.setPitch(pitch);
            return sc;
        });
        scorecard.setOverallScore(overallScore);
        scorecard.setFinalSummary(finalSummary);
        scorecard.setGeneratedAt(LocalDateTime.now());
        Scorecard savedScorecard = scorecardRepository.save(scorecard);

        return new ScorecardResponse(
                savedScorecard.getId(),
                pitch.getId(),
                assessmentStatus,
                savedScorecard.getOverallScore(),
                savedScorecard.getFinalSummary(),
                savedScorecard.getGeneratedAt(),
                dtoMapper.toPitchResponse(pitch),
                session != null ? dtoMapper.toNegotiationSessionResponse(session) : null,
                assessmentDtos,
                voteSummary,
                approvedFeedback.stream().map(dtoMapper::toAudienceFeedbackResponse).toList(),
                offerDtos,
                financialSummary,
                turns.stream().map(dtoMapper::toNegotiationTurnResponse).toList()
        );
    }

    @Transactional(readOnly = true)
    public PitchHistoryResponse getPitchHistory(Long pitchId) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId).orElse(null);
        List<NegotiationTurn> turns = turnRepository.findByPitchIdOrderByTurnNumberAsc(pitchId);
        List<Offer> offers = offerRepository.findByPitchIdOrderByCreatedAtAsc(pitchId);
        List<OfferHistory> allHistory = offerHistoryRepository.findByPitchIdOrderByCreatedAtAsc(pitchId);
        List<AudienceFeedback> approvedFeedback = feedbackRepository
                .findByPitchIdAndModerationStatusOrderByCreatedAtDesc(pitchId, ModerationStatus.APPROVED);
        AudienceVoteSummaryResponse voteSummary = audienceService.getVoteSummary(pitchId, null, null);

        Map<Long, List<OfferHistory>> historyByOfferId = allHistory.stream()
                .collect(Collectors.groupingBy(h -> h.getOffer().getId()));

        List<OfferResponse> offerDtos = offers.stream()
                .map(o -> dtoMapper.toOfferResponse(o, historyByOfferId.getOrDefault(o.getId(), List.of())))
                .toList();

        return new PitchHistoryResponse(
                pitch.getId(),
                pitch.getStartup().getStartupName(),
                session != null ? dtoMapper.toNegotiationSessionResponse(session) : null,
                turns.stream().map(dtoMapper::toNegotiationTurnResponse).toList(),
                offerDtos,
                allHistory.stream().map(dtoMapper::toOfferHistoryResponse).toList(),
                voteSummary,
                approvedFeedback.stream().map(dtoMapper::toAudienceFeedbackResponse).toList()
        );
    }

    private ScorecardResponse.FinancialSummary buildFinancialSummary(Pitch pitch, List<Offer> offers) {
        BigDecimal requestedPostMoney = null;
        BigDecimal requestedEquity = null;
        if (pitch.getPreMoneyValuation() != null && pitch.getPreMoneyValuation().signum() > 0
                && pitch.getFundingRequirement() != null && pitch.getFundingRequirement().signum() > 0) {
            requestedPostMoney = financialCalculationService.calculatePostMoneyValuation(
                    pitch.getPreMoneyValuation(), pitch.getFundingRequirement());
            requestedEquity = financialCalculationService.calculateEquityPercentage(
                    pitch.getFundingRequirement(), requestedPostMoney);
        }

        Offer acceptedOffer = offers.stream()
                .filter(o -> o.getStatus() == OfferStatus.ACCEPTED)
                .findFirst()
                .orElse(null);

        if (acceptedOffer == null) {
            return new ScorecardResponse.FinancialSummary(
                    pitch.getFundingRequirement(),
                    pitch.getPreMoneyValuation(),
                    requestedPostMoney,
                    requestedEquity,
                    null, null, null, null, null, null, null, null
            );
        }

        BigDecimal founderOwnership = financialCalculationService.calculateFounderOwnership(
                acceptedOffer.getEquityPercentage());

        BigDecimal estimatedAnnualRoyalty = null;
        if (pitch.getRevenue() != null && acceptedOffer.getRoyaltyPercentage() != null
                && acceptedOffer.getRoyaltyPercentage().signum() > 0) {
            estimatedAnnualRoyalty = financialCalculationService.calculateTotalRoyaltyPayout(
                    pitch.getRevenue(),
                    acceptedOffer.getRoyaltyPercentage(),
                    acceptedOffer.getRoyaltyCap()
            );
        }

        return new ScorecardResponse.FinancialSummary(
                pitch.getFundingRequirement(),
                pitch.getPreMoneyValuation(),
                requestedPostMoney,
                requestedEquity,
                acceptedOffer.getInvestmentAmount(),
                acceptedOffer.getPreMoneyValuation(),
                acceptedOffer.getPostMoneyValuation(),
                acceptedOffer.getEquityPercentage(),
                founderOwnership,
                acceptedOffer.getRoyaltyPercentage(),
                acceptedOffer.getRoyaltyCap(),
                estimatedAnnualRoyalty
        );
    }

    private BigDecimal averageNonNullScores(BigDecimal... scores) {
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (BigDecimal s : scores) {
            if (s != null) {
                sum = sum.add(s);
                count++;
            }
        }
        if (count == 0) {
            return null;
        }
        return sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal averageAssessmentOverallScores(List<InvestorAssessment> assessments) {
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (InvestorAssessment a : assessments) {
            if (a.getOverallScore() != null) {
                sum = sum.add(a.getOverallScore());
                count++;
            }
        }
        if (count == 0) {
            return null;
        }
        return sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }

    private String buildFactualSummary(
            Pitch pitch,
            List<Offer> offers,
            List<InvestorAssessment> assessments,
            AudienceVoteSummaryResponse votes,
            String assessmentStatus) {
        long acceptedCount = offers.stream().filter(o -> o.getStatus() == OfferStatus.ACCEPTED).count();
        String dealOutcome = acceptedCount > 0
                ? "Deal accepted"
                : offers.isEmpty() ? "No offers submitted yet" : "No accepted deal (" + offers.size() + " offer(s) recorded)";
        String assessmentNote = assessments.isEmpty()
                ? "Investor AI assessments pending."
                : assessments.size() + " investor assessment(s) recorded (" + assessmentStatus + ").";
        return String.format(
                "%s | Status: %s | %s | Audience votes: %d (Invest: %d, Pass: %d, Maybe: %d) | %s",
                pitch.getStartup().getStartupName(),
                pitch.getStatus().name(),
                dealOutcome,
                votes.totalVotes(),
                votes.investCount(),
                votes.passCount(),
                votes.maybeCount(),
                assessmentNote
        );
    }
}
