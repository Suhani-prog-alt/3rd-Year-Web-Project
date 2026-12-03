package com.venturearena.backend.repository;

import com.venturearena.backend.entity.NegotiationTurn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NegotiationTurnRepository extends JpaRepository<NegotiationTurn, Long> {

    @Query("SELECT t FROM NegotiationTurn t JOIN FETCH t.investor WHERE t.session.id = :sessionId ORDER BY t.turnNumber ASC")
    List<NegotiationTurn> findBySessionIdOrderByTurnNumberAsc(@Param("sessionId") Long sessionId);

    @Query("SELECT t FROM NegotiationTurn t JOIN FETCH t.investor WHERE t.session.pitch.id = :pitchId ORDER BY t.turnNumber ASC")
    List<NegotiationTurn> findByPitchIdOrderByTurnNumberAsc(@Param("pitchId") Long pitchId);

    Optional<NegotiationTurn> findTopBySessionIdOrderByTurnNumberDesc(Long sessionId);

    Optional<NegotiationTurn> findBySessionIdAndFounderResponseIsNull(Long sessionId);
}
