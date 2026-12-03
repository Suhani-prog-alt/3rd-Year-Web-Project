package com.venturearena.backend.dto;

import com.venturearena.backend.enums.VoteType;

public record AudienceVoteSummaryResponse(
        Long pitchId,
        long totalVotes,
        long investCount,
        long passCount,
        long maybeCount,
        String lastParticipantId,
        VoteType lastVote
) {
}
