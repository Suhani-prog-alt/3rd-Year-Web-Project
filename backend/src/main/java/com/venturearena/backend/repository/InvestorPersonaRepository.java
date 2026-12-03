package com.venturearena.backend.repository;

import com.venturearena.backend.entity.InvestorPersona;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InvestorPersonaRepository extends JpaRepository<InvestorPersona, Long> {
    Optional<InvestorPersona> findByNameIgnoreCase(String name);
}
