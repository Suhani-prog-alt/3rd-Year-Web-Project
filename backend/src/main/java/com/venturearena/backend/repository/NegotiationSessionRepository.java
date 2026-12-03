package com.venturearena.backend.repository;

import com.venturearena.backend.entity.NegotiationSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NegotiationSessionRepository extends JpaRepository<NegotiationSession, Long> {

    Optional<NegotiationSession> findByPitchId(Long pitchId);

    @Query("SELECT s FROM NegotiationSession s LEFT JOIN FETCH s.currentInvestor JOIN FETCH s.pitch p JOIN FETCH p.startup WHERE p.id = :pitchId")
    Optional<NegotiationSession> findByPitchIdWithDetails(@Param("pitchId") Long pitchId);
}
