package com.venturearena.backend.repository;

import com.venturearena.backend.entity.OfferHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfferHistoryRepository extends JpaRepository<OfferHistory, Long> {

    List<OfferHistory> findByOfferIdOrderByCreatedAtAsc(Long offerId);

    @Query("SELECT h FROM OfferHistory h JOIN FETCH h.offer o WHERE o.pitch.id = :pitchId ORDER BY h.createdAt ASC")
    List<OfferHistory> findByPitchIdOrderByCreatedAtAsc(@Param("pitchId") Long pitchId);
}
