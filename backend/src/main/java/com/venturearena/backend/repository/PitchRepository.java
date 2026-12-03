package com.venturearena.backend.repository;

import com.venturearena.backend.entity.Pitch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PitchRepository extends JpaRepository<Pitch, Long> {

    @Query("SELECT p FROM Pitch p JOIN FETCH p.startup WHERE p.id = :id")
    Optional<Pitch> findByIdWithStartup(@Param("id") Long id);

    @Query("SELECT p FROM Pitch p JOIN FETCH p.startup ORDER BY p.createdAt DESC")
    java.util.List<Pitch> findAllWithStartup();
}
