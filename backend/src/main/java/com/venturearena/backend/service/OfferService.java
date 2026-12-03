package com.venturearena.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.venturearena.backend.dto.CounterOfferRequest;
import com.venturearena.backend.dto.CreateOfferRequest;
import com.venturearena.backend.dto.OfferResponse;
import com.venturearena.backend.entity.*;
import com.venturearena.backend.enums.ArenaEventType;
import com.venturearena.backend.enums.OfferAction;
import com.venturearena.backend.enums.OfferStatus;
import com.venturearena.backend.enums.PitchState;
import com.venturearena.backend.exception.InvalidStateTransitionException;
import com.venturearena.backend.exception.ResourceNotFoundException;
import com.venturearena.backend.repository.*;
import com.venturearena.backend.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OfferService {

    private final PitchRepository pitchRepository;
    private final InvestorPersonaRepository investorPersonaRepository;
    private final NegotiationSessionRepository sessionRepository;
    private final OfferRepository offerRepository;
    private final OfferHistoryRepository offerHistoryRepository;
    private final OfferValidationService offerValidationService;
    private final ArenaWebSocketService webSocketService;
    private final DtoMapper dtoMapper;
    private final ObjectMapper objectMapper;

    public OfferService(
            PitchRepository pitchRepository,
            InvestorPersonaRepository investorPersonaRepository,
            NegotiationSessionRepository sessionRepository,
            OfferRepository offerRepository,
            OfferHistoryRepository offerHistoryRepository,
            OfferValidationService offerValidationService,
            ArenaWebSocketService webSocketService,
            DtoMapper dtoMapper,
            ObjectMapper objectMapper) {
        this.pitchRepository = pitchRepository;
        this.investorPersonaRepository = investorPersonaRepository;
        this.sessionRepository = sessionRepository;
        this.offerRepository = offerRepository;
        this.offerHistoryRepository = offerHistoryRepository;
        this.offerValidationService = offerValidationService;
        this.webSocketService = webSocketService;
        this.dtoMapper = dtoMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> getOffersForPitch(Long pitchId) {
        if (!pitchRepository.existsById(pitchId)) {
            throw new ResourceNotFoundException("Pitch not found with id: " + pitchId);
        }
        return offerRepository.findByPitchIdOrderByCreatedAtAsc(pitchId).stream()
                .map(offer -> dtoMapper.toOfferResponse(
                        offer, offerHistoryRepository.findByOfferIdOrderByCreatedAtAsc(offer.getId())))
                .toList();
    }

    @Transactional
    public OfferResponse createOffer(Long pitchId, CreateOfferRequest request) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        NegotiationSession session = sessionRepository.findByPitchId(pitchId)
                .orElseThrow(() -> new InvalidStateTransitionException(
                        "Cannot create an offer before negotiation has started for pitch: " + pitchId));

        if (session.getStatus() == PitchState.COMPLETED || session.getStatus() == PitchState.DEAL_ACCEPTED) {
            throw new InvalidStateTransitionException("Cannot create offers when session is in state: " + session.getStatus());
        }

        InvestorPersona investor = investorPersonaRepository.findById(request.investorId())
                .orElseThrow(() -> new ResourceNotFoundException("Investor not found with id: " + request.investorId()));

        OfferValidationService.ResolvedOfferTerms terms = offerValidationService.validateAndResolveOfferTerms(
                request.investmentAmount(),
                request.preMoneyValuation(),
                request.equityPercentage(),
                request.royaltyPercentage(),
                request.royaltyCap(),
                request.deadline()
        );

        Offer offer = new Offer();
        offer.setPitch(pitch);
        offer.setInvestor(investor);
        offer.setInvestmentAmount(terms.investmentAmount());
        offer.setPreMoneyValuation(terms.preMoneyValuation());
        offer.setPostMoneyValuation(terms.postMoneyValuation());
        offer.setEquityPercentage(terms.equityPercentage());
        offer.setRoyaltyPercentage(terms.royaltyPercentage());
        offer.setRoyaltyCap(terms.royaltyCap());
        offer.setRoyaltyDuration(request.royaltyDuration());
        offer.setDeadline(request.deadline());
        offer.setConditions(request.conditions());
        offer.setStatus(OfferStatus.PENDING);

        Offer savedOffer = offerRepository.save(offer);
        OfferHistory history = recordHistory(savedOffer, null, serializeTerms(savedOffer), OfferAction.CREATED);

        pitch.setStatus(PitchState.OFFER_PENDING);
        session.setStatus(PitchState.OFFER_PENDING);
        pitchRepository.save(pitch);
        sessionRepository.save(session);

        OfferResponse response = dtoMapper.toOfferResponse(savedOffer, List.of(history));
        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.OFFER_CREATED,
                "New offer submitted by " + investor.getName(),
                response
        );
        return response;
    }

    @Transactional
    public OfferResponse submitCounterOffer(Long offerId, CounterOfferRequest request) {
        Offer parentOffer = offerRepository.findByIdWithDetails(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found with id: " + offerId));

        offerValidationService.validateCanCounter(parentOffer);

        Pitch pitch = parentOffer.getPitch();
        NegotiationSession session = sessionRepository.findByPitchId(pitch.getId())
                .orElseThrow(() -> new InvalidStateTransitionException("Negotiation session not found for pitch"));

        if (session.getStatus() == PitchState.COMPLETED || session.getStatus() == PitchState.DEAL_ACCEPTED) {
            throw new InvalidStateTransitionException("Cannot counter an offer when session is closed or deal accepted");
        }

        OfferValidationService.ResolvedOfferTerms terms = offerValidationService.validateAndResolveOfferTerms(
                request.investmentAmount(),
                request.preMoneyValuation(),
                request.equityPercentage(),
                request.royaltyPercentage(),
                request.royaltyCap(),
                request.deadline()
        );

        String previousTerms = serializeTerms(parentOffer);
        parentOffer.setStatus(OfferStatus.COUNTERED);
        offerRepository.save(parentOffer);

        Offer counterOffer = new Offer();
        counterOffer.setPitch(pitch);
        counterOffer.setInvestor(parentOffer.getInvestor());
        counterOffer.setInvestmentAmount(terms.investmentAmount());
        counterOffer.setPreMoneyValuation(terms.preMoneyValuation());
        counterOffer.setPostMoneyValuation(terms.postMoneyValuation());
        counterOffer.setEquityPercentage(terms.equityPercentage());
        counterOffer.setRoyaltyPercentage(terms.royaltyPercentage());
        counterOffer.setRoyaltyCap(terms.royaltyCap());
        counterOffer.setRoyaltyDuration(request.royaltyDuration());
        counterOffer.setDeadline(request.deadline());
        counterOffer.setConditions(request.conditions());
        counterOffer.setStatus(OfferStatus.PENDING);
        counterOffer.setParentOffer(parentOffer);

        Offer savedCounter = offerRepository.save(counterOffer);
        String newTerms = serializeTerms(savedCounter);

        recordHistory(parentOffer, previousTerms, newTerms, OfferAction.COUNTERED);
        OfferHistory counterCreatedHistory = recordHistory(savedCounter, previousTerms, newTerms, OfferAction.CREATED);

        pitch.setStatus(PitchState.COUNTER_PENDING);
        session.setStatus(PitchState.COUNTER_PENDING);
        pitchRepository.save(pitch);
        sessionRepository.save(session);

        OfferResponse response = dtoMapper.toOfferResponse(savedCounter, List.of(counterCreatedHistory));
        webSocketService.publishPitchEvent(
                pitch.getId(),
                ArenaEventType.COUNTEROFFER_CREATED,
                "Counteroffer submitted against offer #" + parentOffer.getId(),
                response
        );
        return response;
    }

    @Transactional
    public OfferResponse acceptOffer(Long offerId) {
        Offer offer = offerRepository.findByIdWithDetails(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found with id: " + offerId));

        Pitch pitch = offer.getPitch();
        boolean alreadyAccepted = offerRepository.existsByPitchIdAndStatus(pitch.getId(), OfferStatus.ACCEPTED);
        offerValidationService.validateCanAccept(offer, alreadyAccepted);

        NegotiationSession session = sessionRepository.findByPitchId(pitch.getId())
                .orElseThrow(() -> new InvalidStateTransitionException("Negotiation session not found for pitch"));

        if (session.getStatus() == PitchState.COMPLETED) {
            throw new InvalidStateTransitionException("Cannot accept offer on a completed negotiation session");
        }

        String previousTerms = serializeTerms(offer);
        offer.setStatus(OfferStatus.ACCEPTED);
        Offer savedOffer = offerRepository.save(offer);
        recordHistory(savedOffer, previousTerms, serializeTerms(savedOffer), OfferAction.ACCEPTED);

        // Close out any competing pending offers on the same pitch
        List<Offer> otherPending = offerRepository.findByPitchIdAndStatus(pitch.getId(), OfferStatus.PENDING);
        for (Offer competing : otherPending) {
            if (!competing.getId().equals(savedOffer.getId())) {
                String compPrev = serializeTerms(competing);
                competing.setStatus(OfferStatus.REJECTED);
                offerRepository.save(competing);
                recordHistory(competing, compPrev, serializeTerms(competing), OfferAction.REJECTED);
            }
        }

        pitch.setStatus(PitchState.DEAL_ACCEPTED);
        session.setStatus(PitchState.DEAL_ACCEPTED);
        session.setCompletedAt(LocalDateTime.now());
        pitchRepository.save(pitch);
        sessionRepository.save(session);

        List<OfferHistory> history = offerHistoryRepository.findByOfferIdOrderByCreatedAtAsc(savedOffer.getId());
        OfferResponse response = dtoMapper.toOfferResponse(savedOffer, history);

        webSocketService.publishPitchEvent(
                pitch.getId(),
                ArenaEventType.DEAL_ACCEPTED,
                "Deal accepted with " + offer.getInvestor().getName(),
                response
        );
        return response;
    }

    @Transactional
    public OfferResponse rejectOffer(Long offerId) {
        Offer offer = offerRepository.findByIdWithDetails(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found with id: " + offerId));

        offerValidationService.validateCanReject(offer);

        Pitch pitch = offer.getPitch();
        NegotiationSession session = sessionRepository.findByPitchId(pitch.getId())
                .orElseThrow(() -> new InvalidStateTransitionException("Negotiation session not found for pitch"));

        String previousTerms = serializeTerms(offer);
        offer.setStatus(OfferStatus.REJECTED);
        Offer savedOffer = offerRepository.save(offer);
        recordHistory(savedOffer, previousTerms, serializeTerms(savedOffer), OfferAction.REJECTED);

        boolean hasRemainingPending = offerRepository.existsByPitchIdAndStatus(pitch.getId(), OfferStatus.PENDING);
        if (!hasRemainingPending) {
            pitch.setStatus(PitchState.DEAL_REJECTED);
            session.setStatus(PitchState.DEAL_REJECTED);
            pitchRepository.save(pitch);
            sessionRepository.save(session);
        }

        List<OfferHistory> history = offerHistoryRepository.findByOfferIdOrderByCreatedAtAsc(savedOffer.getId());
        OfferResponse response = dtoMapper.toOfferResponse(savedOffer, history);

        webSocketService.publishPitchEvent(
                pitch.getId(),
                ArenaEventType.DEAL_REJECTED,
                "Offer #" + offer.getId() + " rejected",
                response
        );
        return response;
    }

    private OfferHistory recordHistory(Offer offer, String previousTerms, String newTerms, OfferAction action) {
        OfferHistory history = new OfferHistory();
        history.setOffer(offer);
        history.setPreviousTerms(previousTerms);
        history.setNewTerms(newTerms);
        history.setAction(action);
        return offerHistoryRepository.save(history);
    }

    private String serializeTerms(Offer offer) {
        Map<String, Object> terms = new LinkedHashMap<>();
        terms.put("investmentAmount", offer.getInvestmentAmount().toPlainString());
        terms.put("preMoneyValuation", offer.getPreMoneyValuation().toPlainString());
        terms.put("postMoneyValuation", offer.getPostMoneyValuation().toPlainString());
        terms.put("equityPercentage", offer.getEquityPercentage().toPlainString());
        terms.put("royaltyPercentage", offer.getRoyaltyPercentage() != null ? offer.getRoyaltyPercentage().toPlainString() : "0");
        terms.put("royaltyCap", offer.getRoyaltyCap() != null ? offer.getRoyaltyCap().toPlainString() : null);
        terms.put("royaltyDuration", offer.getRoyaltyDuration());
        terms.put("deadline", offer.getDeadline() != null ? offer.getDeadline().toString() : null);
        terms.put("conditions", offer.getConditions());
        terms.put("status", offer.getStatus().name());
        try {
            return objectMapper.writeValueAsString(terms);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize offer terms", ex);
        }
    }
}
