package com.venturearena.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "investor_personas", indexes = {
        @Index(name = "idx_investor_name", columnList = "name", unique = true)
})
public class InvestorPersona {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 150)
    private String name;

    @Column(name = "specialization", nullable = false, length = 200)
    private String specialization;

    @Column(name = "personality", columnDefinition = "TEXT")
    private String personality;

    @Column(name = "evaluation_criteria", columnDefinition = "TEXT")
    private String evaluationCriteria;

    public InvestorPersona() {
    }

    public InvestorPersona(String name, String specialization, String personality, String evaluationCriteria) {
        this.name = name;
        this.specialization = specialization;
        this.personality = personality;
        this.evaluationCriteria = evaluationCriteria;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getPersonality() { return personality; }
    public void setPersonality(String personality) { this.personality = personality; }

    public String getEvaluationCriteria() { return evaluationCriteria; }
    public void setEvaluationCriteria(String evaluationCriteria) { this.evaluationCriteria = evaluationCriteria; }
}
