package com.venturearena.backend.service;

import com.venturearena.backend.dto.CreatePitchRequest;
import com.venturearena.backend.dto.PitchResponse;
import com.venturearena.backend.dto.UpdatePitchRequest;
import com.venturearena.backend.entity.Pitch;
import com.venturearena.backend.entity.Startup;
import com.venturearena.backend.enums.PitchState;
import com.venturearena.backend.exception.BusinessValidationException;
import com.venturearena.backend.exception.InvalidStateTransitionException;
import com.venturearena.backend.exception.ResourceNotFoundException;
import com.venturearena.backend.repository.PitchRepository;
import com.venturearena.backend.repository.StartupRepository;
import com.venturearena.backend.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PitchService {

    private final PitchRepository pitchRepository;
    private final StartupRepository startupRepository;
    private final DtoMapper dtoMapper;

    public PitchService(PitchRepository pitchRepository, StartupRepository startupRepository, DtoMapper dtoMapper) {
        this.pitchRepository = pitchRepository;
        this.startupRepository = startupRepository;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public PitchResponse createPitch(CreatePitchRequest request) {
        Startup startup;
        if (request.startupId() != null) {
            startup = startupRepository.findById(request.startupId())
                    .orElseThrow(() -> new ResourceNotFoundException("Startup not found with id: " + request.startupId()));
        } else {
            if (request.startupName() == null || request.startupName().isBlank()) {
                throw new BusinessValidationException("Startup name is required when startupId is not provided");
            }
            startup = new Startup();
            startup.setStartupName(request.startupName().trim());
            startup.setIndustry(request.industry());
            startup.setDescription(request.description());
            startup.setBusinessModel(request.businessModel());
            startup.setTargetMarket(request.targetMarket());
            startup = startupRepository.save(startup);
        }

        Pitch pitch = new Pitch();
        pitch.setStartup(startup);
        pitch.setProblemStatement(request.problemStatement());
        pitch.setProposedSolution(request.proposedSolution());
        pitch.setMarketSize(request.marketSize());
        pitch.setRevenue(request.revenue());
        pitch.setFundingRequirement(request.fundingRequirement());
        pitch.setPreMoneyValuation(request.preMoneyValuation());
        pitch.setTraction(request.traction());
        pitch.setTeamDetails(request.teamDetails());
        pitch.setStatus(PitchState.CREATED);

        Pitch saved = pitchRepository.save(pitch);
        return dtoMapper.toPitchResponse(saved);
    }

    @Transactional(readOnly = true)
    public java.util.List<PitchResponse> listPitches() {
        return pitchRepository.findAllWithStartup().stream()
                .map(dtoMapper::toPitchResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PitchResponse getPitch(Long pitchId) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));
        return dtoMapper.toPitchResponse(pitch);
    }

    @Transactional
    public PitchResponse updatePitch(Long pitchId, UpdatePitchRequest request) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        if (pitch.getStatus() == PitchState.DEAL_ACCEPTED || pitch.getStatus() == PitchState.COMPLETED) {
            throw new InvalidStateTransitionException("Cannot modify pitch details after deal closure");
        }

        Startup startup = pitch.getStartup();
        if (request.startupName() != null && !request.startupName().isBlank()) {
            startup.setStartupName(request.startupName().trim());
        }
        if (request.industry() != null) {
            startup.setIndustry(request.industry());
        }
        if (request.description() != null) {
            startup.setDescription(request.description());
        }
        if (request.businessModel() != null) {
            startup.setBusinessModel(request.businessModel());
        }
        if (request.targetMarket() != null) {
            startup.setTargetMarket(request.targetMarket());
        }
        startupRepository.save(startup);

        if (request.problemStatement() != null) {
            pitch.setProblemStatement(request.problemStatement());
        }
        if (request.proposedSolution() != null) {
            pitch.setProposedSolution(request.proposedSolution());
        }
        if (request.marketSize() != null) {
            pitch.setMarketSize(request.marketSize());
        }
        if (request.revenue() != null) {
            pitch.setRevenue(request.revenue());
        }
        if (request.fundingRequirement() != null) {
            pitch.setFundingRequirement(request.fundingRequirement());
        }
        if (request.preMoneyValuation() != null) {
            pitch.setPreMoneyValuation(request.preMoneyValuation());
        }
        if (request.traction() != null) {
            pitch.setTraction(request.traction());
        }
        if (request.teamDetails() != null) {
            pitch.setTeamDetails(request.teamDetails());
        }

        if (pitch.getStatus() == PitchState.PITCH_UPLOADED) {
            pitch.setStatus(PitchState.PITCH_REVIEW);
        }

        Pitch updated = pitchRepository.save(pitch);
        return dtoMapper.toPitchResponse(updated);
    }

    @Transactional
    public PitchResponse applyAiExtractedFields(Long pitchId, com.venturearena.backend.dto.AiExtractedFieldsRequest request) {
        Pitch pitch = pitchRepository.findByIdWithStartup(pitchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));

        if (pitch.getStatus() == PitchState.DEAL_ACCEPTED || pitch.getStatus() == PitchState.COMPLETED) {
            throw new InvalidStateTransitionException("Cannot update extracted fields after deal closure");
        }

        if (request.problemStatement() != null) {
            pitch.setProblemStatement(request.problemStatement());
        }
        if (request.proposedSolution() != null) {
            pitch.setProposedSolution(request.proposedSolution());
        }
        if (request.marketSize() != null) {
            pitch.setMarketSize(request.marketSize());
        }
        if (request.revenue() != null) {
            pitch.setRevenue(request.revenue());
        }
        if (request.fundingRequirement() != null) {
            pitch.setFundingRequirement(request.fundingRequirement());
        }
        if (request.preMoneyValuation() != null) {
            pitch.setPreMoneyValuation(request.preMoneyValuation());
        }
        if (request.traction() != null) {
            pitch.setTraction(request.traction());
        }
        if (request.teamDetails() != null) {
            pitch.setTeamDetails(request.teamDetails());
        }

        if (pitch.getStatus() == PitchState.PITCH_UPLOADED) {
            pitch.setStatus(PitchState.PITCH_REVIEW);
        }

        return dtoMapper.toPitchResponse(pitchRepository.save(pitch));
    }
}
