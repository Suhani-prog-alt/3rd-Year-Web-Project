package com.venturearena.backend.repository;

import com.venturearena.backend.entity.AudienceFeedback;
import com.venturearena.backend.enums.ModerationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AudienceFeedbackRepository extends JpaRepository<AudienceFeedback, Long> {

    List<AudienceFeedback> findByPitchIdOrderByCreatedAtDesc(Long pitchId);

    List<AudienceFeedback> findByPitchIdAndModerationStatusOrderByCreatedAtDesc(Long pitchId, ModerationStatus status);
}
