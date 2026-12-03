package com.venturearena.backend.entity;

import com.venturearena.backend.enums.VoteType;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audience_votes", indexes = {
        @Index(name = "idx_vote_pitch", columnList = "pitch_id"),
        @Index(name = "idx_vote_pitch_participant", columnList = "pitch_id, participant_id", unique = true)
})
public class AudienceVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pitch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_vote_pitch"))
    private Pitch pitch;

    @Column(name = "participant_id", nullable = false, length = 100)
    private String participantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vote", nullable = false, length = 20)
    private VoteType vote;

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

    public Pitch getPitch() { return pitch; }
    public void setPitch(Pitch pitch) { this.pitch = pitch; }

    public String getParticipantId() { return participantId; }
    public void setParticipantId(String participantId) { this.participantId = participantId; }

    public VoteType getVote() { return vote; }
    public void setVote(VoteType vote) { this.vote = vote; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
