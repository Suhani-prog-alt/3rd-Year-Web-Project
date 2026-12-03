package com.venturearena.backend.repository;

import com.venturearena.backend.entity.Scorecard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ScorecardRepository extends JpaRepository<Scorecard, Long> {

    Optional<Scorecard> findByPitchId(Long pitchId);
}
