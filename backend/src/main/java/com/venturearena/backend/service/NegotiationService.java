package com.venturearena.backend.service;

import com.venturearena.backend.dto.*;
import com.venturearena.backend.entity.InvestorPersona;
import com.venturearena.backend.entity.NegotiationSession;
import com.venturearena.backend.entity.NegotiationTurn;
import com.venturearena.backend.entity.Pitch;
import com.venturearena.backend.enums.ArenaEventType;
import com.venturearena.backend.enums.PitchState;
import com.venturearena.backend.exception.BusinessValidationException;
import com.venturearena.backend.exception.InvalidStateTransitionException;
import com.venturearena.backend.exception.ResourceNotFoundException;
import com.venturearena.backend.repository.InvestorPersonaRepository;
import com.venturearena.backend.repository.NegotiationSessionRepository;
import com.venturearena.backend.repository.NegotiationTurnRepository;
import com.venturearena.backend.repository.PitchRepository;
import com.venturearena.backend.util.DtoMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class NegotiationService {

    private final PitchRepository pitchRepository;
    private final InvestorPersonaRepository investorPersonaRepository;
    private final NegotiationSessionRepository sessionRepository;
    private final NegotiationTurnRepository turnRepository;
    private final AiEngineClient aiEngineClient;
    private final ArenaWebSocketService webSocketService;
    private final DtoMapper dtoMapper;

    public NegotiationService(
            PitchRepository pitchRepository,
            InvestorPersonaRepository investorPersonaRepository,
            NegotiationSessionRepository sessionRepository,
            NegotiationTurnRepository turnRepository,
            AiEngineClient aiEngineClient,
            ArenaWebSocketService webSocketService,
            DtoMapper dtoMapper) {
        this.pitchRepository = pitchRepository;
        this.investorPersonaRepository = investorPersonaRepository;
        this.sessionRepository = sessionRepository;
        this.turnRepository = turnRepository;
        this.aiEngineClient = aiEngineClient;
        this.webSocketService = webSocketService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public NegotiationSessionResponse startNegotiation(Long pitchId) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        validatePitchReadyForNegotiation(pitch);

        if (sessionRepository.findByPitchId(pitchId).isPresent()) {
            throw new InvalidStateTransitionException("Negotiation session has already been started for pitch: " + pitchId);
        }

        List<InvestorPersona> investors = loadFiveInvestors();
        InvestorPersona firstInvestor = investors.get(0);

        pitch.setStatus(PitchState.NEGOTIATION_ACTIVE);
        pitchRepository.save(pitch);

        NegotiationSession session = new NegotiationSession();
        session.setPitch(pitch);
        session.setCurrentRound(1);
        session.setCurrentInvestor(firstInvestor);
        session.setStatus(PitchState.NEGOTIATION_ACTIVE);
        session.setStartedAt(LocalDateTime.now());
        NegotiationSession saved = sessionRepository.save(session);

        NegotiationSessionResponse response = dtoMapper.toNegotiationSessionResponse(saved);
        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.NEGOTIATION_STARTED,
                "Negotiation started with active investor: " + firstInvestor.getName(),
                response
        );
        return response;
    }

    @Transactional(readOnly = true)
    public List<InvestorPersonaResponse> getAllInvestors() {
        return loadFiveInvestors().stream()
                .map(dtoMapper::toInvestorPersonaResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SessionDetailsResponse getSessionDetails(Long pitchId) {
        if (!pitchRepository.existsById(pitchId)) {
            throw new ResourceNotFoundException("Pitch not found with id: " + pitchId);
        }
        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId).orElse(null);
        List<NegotiationTurnResponse> turns = turnRepository.findByPitchIdOrderByTurnNumberAsc(pitchId)
                .stream()
                .map(dtoMapper::toNegotiationTurnResponse)
                .toList();
        return new SessionDetailsResponse(
                session != null ? dtoMapper.toNegotiationSessionResponse(session) : null,
                turns
        );
    }

    @Transactional(readOnly = true)
    public List<InvestorPersonaResponse> getInvestorsForPitch(Long pitchId) {
        if (!pitchRepository.existsById(pitchId)) {
            throw new ResourceNotFoundException("Pitch not found with id: " + pitchId);
        }
        return loadFiveInvestors().stream()
                .map(dtoMapper::toInvestorPersonaResponse)
                .toList();
    }

    @Transactional
    public NegotiationTurnResponse submitQuestion(Long pitchId, QuestionRequest request) {
        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId)
                .orElseThrow(() -> new InvalidStateTransitionException(
                        "Negotiation has not started for pitch: " + pitchId));

        ensureSessionAcceptsTurns(session);

        if (turnRepository.findBySessionIdAndFounderResponseIsNull(session.getId()).isPresent()) {
            throw new InvalidStateTransitionException(
                    "Active investor question is still awaiting founder response");
        }

        InvestorPersona investor = investorPersonaRepository.findById(request.investorId())
                .orElseThrow(() -> new ResourceNotFoundException("Investor not found with id: " + request.investorId()));

        if (session.getCurrentInvestor() != null
                && !session.getCurrentInvestor().getId().equals(investor.getId())) {
            throw new InvalidStateTransitionException(
                    "It is currently " + session.getCurrentInvestor().getName() + "'s turn to question");
        }

        List<NegotiationTurn> previousTurns = turnRepository.findBySessionIdOrderByTurnNumberAsc(session.getId());
        int nextTurnNumber = previousTurns.isEmpty()
                ? 1
                : previousTurns.get(previousTurns.size() - 1).getTurnNumber() + 1;

        String questionText = (request.question() != null && !request.question().isBlank())
                ? request.question().trim()
                : aiEngineClient.generateInvestorQuestion(session.getPitch(), investor, previousTurns);

        NegotiationTurn turn = new NegotiationTurn();
        turn.setSession(session);
        turn.setInvestor(investor);
        turn.setQuestion(questionText);
        turn.setTurnNumber(nextTurnNumber);

        session.setCurrentInvestor(investor);
        sessionRepository.save(session);

        NegotiationTurn savedTurn = turnRepository.save(turn);
        NegotiationTurnResponse response = dtoMapper.toNegotiationTurnResponse(savedTurn);

        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.INVESTOR_QUESTION_PUBLISHED,
                investor.getName() + " asked question #" + nextTurnNumber,
                response
        );
        return response;
    }

    @Transactional
    public NegotiationTurnResponse submitFounderAnswer(Long pitchId, AnswerRequest request) {
        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId)
                .orElseThrow(() -> new InvalidStateTransitionException(
                        "Negotiation has not started for pitch: " + pitchId));

        ensureSessionAcceptsTurns(session);

        NegotiationTurn turn;
        if (request.turnId() != null) {
            turn = turnRepository.findById(request.turnId())
                    .orElseThrow(() -> new ResourceNotFoundException("Negotiation turn not found with id: " + request.turnId()));
            if (!turn.getSession().getId().equals(session.getId())) {
                throw new BusinessValidationException("Turn does not belong to this pitch's negotiation session");
            }
        } else {
            turn = turnRepository.findBySessionIdAndFounderResponseIsNull(session.getId())
                    .orElseThrow(() -> new InvalidStateTransitionException(
                            "No active unanswered investor question found for pitch: " + pitchId));
        }

        if (turn.getFounderResponse() != null && !turn.getFounderResponse().isBlank()) {
            throw new InvalidStateTransitionException("Founder response has already been recorded for turn " + turn.getTurnNumber());
        }

        turn.setFounderResponse(request.founderResponse().trim());
        NegotiationTurn savedTurn = turnRepository.save(turn);

        advanceToNextInvestor(session);
        sessionRepository.save(session);

        NegotiationTurnResponse response = dtoMapper.toNegotiationTurnResponse(savedTurn);
        Map<String, Object> eventPayload = new java.util.LinkedHashMap<>();
        eventPayload.put("turn", response);
        eventPayload.put("nextInvestorId", session.getCurrentInvestor() != null ? session.getCurrentInvestor().getId() : null);
        eventPayload.put("nextInvestorName", session.getCurrentInvestor() != null ? session.getCurrentInvestor().getName() : null);
        eventPayload.put("currentRound", session.getCurrentRound());

        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.FOUNDER_RESPONSE_RECEIVED,
                "Founder responded to turn #" + savedTurn.getTurnNumber(),
                eventPayload
        );
        return response;
    }

    /**
     * Host action to advance the active investor turn or reopen active negotiation from DEAL_REJECTED.
     */
    @Transactional
    public NegotiationSessionResponse advanceSession(Long pitchId) {
        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Negotiation session not found for pitch: " + pitchId));

        PitchState status = session.getStatus();
        if (status == PitchState.COMPLETED || status == PitchState.DEAL_ACCEPTED) {
            throw new InvalidStateTransitionException("Cannot advance a closed or deal-accepted session");
        }

        if (turnRepository.findBySessionIdAndFounderResponseIsNull(session.getId()).isPresent()) {
            throw new InvalidStateTransitionException("Cannot advance turn while an investor question awaits a founder response");
        }

        if (status == PitchState.DEAL_REJECTED || status == PitchState.PITCH_REVIEW) {
            session.setStatus(PitchState.NEGOTIATION_ACTIVE);
            session.getPitch().setStatus(PitchState.NEGOTIATION_ACTIVE);
            pitchRepository.save(session.getPitch());
        }

        advanceToNextInvestor(session);
        NegotiationSession saved = sessionRepository.save(session);
        NegotiationSessionResponse response = dtoMapper.toNegotiationSessionResponse(saved);

        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.SESSION_UPDATED,
                "Host advanced session to round " + saved.getCurrentRound(),
                response
        );
        return response;
    }

    /**
     * Host action to close/complete a negotiation session.
     */
    @Transactional
    public NegotiationSessionResponse completeSession(Long pitchId) {
        NegotiationSession session = sessionRepository.findByPitchIdWithDetails(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Negotiation session not found for pitch: " + pitchId));

        if (session.getStatus() == PitchState.COMPLETED) {
            throw new InvalidStateTransitionException("Negotiation session is already completed");
        }

        session.setStatus(PitchState.COMPLETED);
        session.setCompletedAt(LocalDateTime.now());
        session.getPitch().setStatus(PitchState.COMPLETED);

        pitchRepository.save(session.getPitch());
        NegotiationSession saved = sessionRepository.save(session);
        NegotiationSessionResponse response = dtoMapper.toNegotiationSessionResponse(saved);

        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.SESSION_COMPLETED,
                "Negotiation session closed by host",
                response
        );
        return response;
    }

    private void validatePitchReadyForNegotiation(Pitch pitch) {
        if (pitch.getStatus() == PitchState.COMPLETED || pitch.getStatus() == PitchState.DEAL_ACCEPTED) {
            throw new InvalidStateTransitionException("Pitch is already closed and cannot start a new negotiation");
        }
        boolean hasCoreContent = (pitch.getProblemStatement() != null && !pitch.getProblemStatement().isBlank())
                || (pitch.getProposedSolution() != null && !pitch.getProposedSolution().isBlank())
                || (pitch.getExtractedText() != null && !pitch.getExtractedText().isBlank());
        if (!hasCoreContent) {
            throw new BusinessValidationException(
                    "Pitch must have problem statement, proposed solution, or extracted PDF content before starting negotiation");
        }
        if (pitch.getFundingRequirement() == null || pitch.getFundingRequirement().signum() <= 0) {
            throw new BusinessValidationException("Valid positive funding requirement is required before starting negotiation");
        }
        if (pitch.getPreMoneyValuation() == null || pitch.getPreMoneyValuation().signum() <= 0) {
            throw new BusinessValidationException("Valid positive pre-money valuation is required before starting negotiation");
        }
    }

    private void ensureSessionAcceptsTurns(NegotiationSession session) {
        PitchState state = session.getStatus();
        if (state == PitchState.COMPLETED || state == PitchState.DEAL_ACCEPTED || state == PitchState.DEAL_REJECTED) {
            throw new InvalidStateTransitionException("Negotiation turns are closed in current state: " + state);
        }
    }

    private void advanceToNextInvestor(NegotiationSession session) {
        List<InvestorPersona> investors = loadFiveInvestors();
        if (investors.isEmpty()) {
            return;
        }
        Long currentId = session.getCurrentInvestor() != null ? session.getCurrentInvestor().getId() : null;
        int currentIndex = -1;
        for (int i = 0; i < investors.size(); i++) {
            if (investors.get(i).getId().equals(currentId)) {
                currentIndex = i;
                break;
            }
        }
        int nextIndex = (currentIndex + 1) % investors.size();
        if (currentIndex >= 0 && nextIndex == 0) {
            session.setCurrentRound(session.getCurrentRound() + 1);
        }
        session.setCurrentInvestor(investors.get(nextIndex));
    }

    private List<InvestorPersona> loadFiveInvestors() {
        List<InvestorPersona> investors = investorPersonaRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
        if (investors.size() < 5) {
            throw new BusinessValidationException("Arena requires 5 configured investor personas; found " + investors.size());
        }
        return investors.subList(0, 5);
    }
}
