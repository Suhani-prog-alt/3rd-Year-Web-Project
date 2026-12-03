package com.venturearena.backend.repository;

import com.venturearena.backend.entity.AudienceVote;
import com.venturearena.backend.enums.VoteType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AudienceVoteRepository extends JpaRepository<AudienceVote, Long> {

    List<AudienceVote> findByPitchId(Long pitchId);

    Optional<AudienceVote> findByPitchIdAndParticipantId(Long pitchId, String participantId);

    long countByPitchIdAndVote(Long pitchId, VoteType vote);

    long countByPitchId(Long pitchId);
}
