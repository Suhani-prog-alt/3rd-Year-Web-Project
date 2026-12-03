package com.venturearena.backend.service;

import com.venturearena.backend.dto.AudienceFeedbackRequest;
import com.venturearena.backend.dto.AudienceFeedbackResponse;
import com.venturearena.backend.dto.AudienceVoteRequest;
import com.venturearena.backend.dto.AudienceVoteSummaryResponse;
import com.venturearena.backend.entity.AudienceFeedback;
import com.venturearena.backend.entity.AudienceVote;
import com.venturearena.backend.entity.Pitch;
import com.venturearena.backend.enums.ArenaEventType;
import com.venturearena.backend.enums.ModerationStatus;
import com.venturearena.backend.enums.VoteType;
import com.venturearena.backend.exception.ResourceNotFoundException;
import com.venturearena.backend.repository.AudienceFeedbackRepository;
import com.venturearena.backend.repository.AudienceVoteRepository;
import com.venturearena.backend.repository.PitchRepository;
import com.venturearena.backend.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AudienceService {

    private final PitchRepository pitchRepository;
    private final AudienceVoteRepository voteRepository;
    private final AudienceFeedbackRepository feedbackRepository;
    private final ArenaWebSocketService webSocketService;
    private final DtoMapper dtoMapper;

    public AudienceService(
            PitchRepository pitchRepository,
            AudienceVoteRepository voteRepository,
            AudienceFeedbackRepository feedbackRepository,
            ArenaWebSocketService webSocketService,
            DtoMapper dtoMapper) {
        this.pitchRepository = pitchRepository;
        this.voteRepository = voteRepository;
        this.feedbackRepository = feedbackRepository;
        this.webSocketService = webSocketService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public AudienceVoteSummaryResponse submitVote(Long pitchId, AudienceVoteRequest request) {
        Pitch pitch = pitchRepository.findById(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        String participantId = request.participantId().trim();
        AudienceVote vote = voteRepository.findByPitchIdAndParticipantId(pitchId, participantId)
                .orElseGet(() -> {
                    AudienceVote v = new AudienceVote();
                    v.setPitch(pitch);
                    v.setParticipantId(participantId);
                    return v;
                });
        vote.setVote(request.vote());
        voteRepository.save(vote);

        AudienceVoteSummaryResponse summary = getVoteSummary(pitchId, participantId, request.vote());
        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.AUDIENCE_VOTE_UPDATED,
                "Audience voting tally updated",
                summary
        );
        return summary;
    }

    @Transactional
    public AudienceFeedbackResponse submitFeedback(Long pitchId, AudienceFeedbackRequest request) {
        Pitch pitch = pitchRepository.findById(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        AudienceFeedback feedback = new AudienceFeedback();
        feedback.setPitch(pitch);
        feedback.setParticipantId(request.participantId().trim());
        feedback.setFeedback(request.feedback().trim());
        feedback.setModerationStatus(ModerationStatus.APPROVED);

        AudienceFeedback saved = feedbackRepository.save(feedback);
        AudienceFeedbackResponse response = dtoMapper.toAudienceFeedbackResponse(saved);

        webSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.AUDIENCE_FEEDBACK_RECEIVED,
                "New audience feedback submitted",
                response
        );
        return response;
    }

    @Transactional(readOnly = true)
    public com.venturearena.backend.dto.AudienceOverviewResponse getAudienceOverview(Long pitchId) {
        if (!pitchRepository.existsById(pitchId)) {
            throw new ResourceNotFoundException("Pitch not found with id: " + pitchId);
        }
        AudienceVoteSummaryResponse summary = getVoteSummary(pitchId, null, null);
        java.util.List<AudienceFeedbackResponse> feedbackList = feedbackRepository
                .findByPitchIdAndModerationStatusOrderByCreatedAtDesc(pitchId, ModerationStatus.APPROVED)
                .stream()
                .map(dtoMapper::toAudienceFeedbackResponse)
                .toList();
        return new com.venturearena.backend.dto.AudienceOverviewResponse(summary, feedbackList);
    }

    @Transactional(readOnly = true)
    public AudienceVoteSummaryResponse getVoteSummary(Long pitchId, String lastParticipantId, VoteType lastVote) {
        long total = voteRepository.countByPitchId(pitchId);
        long invest = voteRepository.countByPitchIdAndVote(pitchId, VoteType.INVEST);
        long pass = voteRepository.countByPitchIdAndVote(pitchId, VoteType.PASS);
        long maybe = voteRepository.countByPitchIdAndVote(pitchId, VoteType.MAYBE);
        return new AudienceVoteSummaryResponse(pitchId, total, invest, pass, maybe, lastParticipantId, lastVote);
    }
}
