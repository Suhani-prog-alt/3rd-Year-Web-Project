package com.venturearena.backend.repository;

import com.venturearena.backend.entity.InvestorAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvestorAssessmentRepository extends JpaRepository<InvestorAssessment, Long> {

    @Query("SELECT a FROM InvestorAssessment a JOIN FETCH a.investor WHERE a.pitch.id = :pitchId")
    List<InvestorAssessment> findByPitchIdWithInvestor(@Param("pitchId") Long pitchId);

    Optional<InvestorAssessment> findByPitchIdAndInvestorId(Long pitchId, Long investorId);
}
