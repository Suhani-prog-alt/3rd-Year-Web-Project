package com.venturearena.backend.repository;

import com.venturearena.backend.entity.Offer;
import com.venturearena.backend.enums.OfferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OfferRepository extends JpaRepository<Offer, Long> {

    @Query("SELECT o FROM Offer o JOIN FETCH o.investor JOIN FETCH o.pitch WHERE o.id = :id")
    Optional<Offer> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT o FROM Offer o JOIN FETCH o.investor WHERE o.pitch.id = :pitchId ORDER BY o.createdAt ASC")
    List<Offer> findByPitchIdOrderByCreatedAtAsc(@Param("pitchId") Long pitchId);

    List<Offer> findByPitchIdAndStatus(Long pitchId, OfferStatus status);

    boolean existsByPitchIdAndStatus(Long pitchId, OfferStatus status);
}
