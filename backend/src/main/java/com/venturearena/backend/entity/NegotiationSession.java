package com.venturearena.backend.entity;

import com.venturearena.backend.enums.PitchState;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "negotiation_sessions", indexes = {
        @Index(name = "idx_neg_session_pitch", columnList = "pitch_id", unique = true),
        @Index(name = "idx_neg_session_status", columnList = "status")
})
public class NegotiationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pitch_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_session_pitch"))
    private Pitch pitch;

    @Column(name = "current_round", nullable = false)
    private Integer currentRound = 1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_investor_id", foreignKey = @ForeignKey(name = "fk_session_current_investor"))
    private InvestorPersona currentInvestor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PitchState status = PitchState.NEGOTIATION_ACTIVE;

    @Column(name = "started_at", nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }
        if (this.currentRound == null) {
            this.currentRound = 1;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Pitch getPitch() { return pitch; }
    public void setPitch(Pitch pitch) { this.pitch = pitch; }

    public Integer getCurrentRound() { return currentRound; }
    public void setCurrentRound(Integer currentRound) { this.currentRound = currentRound; }

    public InvestorPersona getCurrentInvestor() { return currentInvestor; }
    public void setCurrentInvestor(InvestorPersona currentInvestor) { this.currentInvestor = currentInvestor; }

    public PitchState getStatus() { return status; }
    public void setStatus(PitchState status) { this.status = status; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
