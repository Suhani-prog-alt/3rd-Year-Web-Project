package com.venturearena.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "negotiation_turns", indexes = {
        @Index(name = "idx_neg_turns_session", columnList = "session_id"),
        @Index(name = "idx_neg_turns_session_turn", columnList = "session_id, turn_number", unique = true)
})
public class NegotiationTurn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false, foreignKey = @ForeignKey(name = "fk_turn_session"))
    private NegotiationSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "investor_id", nullable = false, foreignKey = @ForeignKey(name = "fk_turn_investor"))
    private InvestorPersona investor;

    @Column(name = "question", nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(name = "founder_response", columnDefinition = "TEXT")
    private String founderResponse;

    @Column(name = "turn_number", nullable = false)
    private Integer turnNumber;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public NegotiationSession getSession() { return session; }
    public void setSession(NegotiationSession session) { this.session = session; }

    public InvestorPersona getInvestor() { return investor; }
    public void setInvestor(InvestorPersona investor) { this.investor = investor; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getFounderResponse() { return founderResponse; }
    public void setFounderResponse(String founderResponse) { this.founderResponse = founderResponse; }

    public Integer getTurnNumber() { return turnNumber; }
    public void setTurnNumber(Integer turnNumber) { this.turnNumber = turnNumber; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
