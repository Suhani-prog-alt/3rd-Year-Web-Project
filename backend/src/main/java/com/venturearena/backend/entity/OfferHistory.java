package com.venturearena.backend.entity;

import com.venturearena.backend.enums.OfferAction;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "offer_history", indexes = {
        @Index(name = "idx_offer_history_offer", columnList = "offer_id"),
        @Index(name = "idx_offer_history_created", columnList = "created_at")
})
public class OfferHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_history_offer"))
    private Offer offer;

    @Column(name = "previous_terms", columnDefinition = "TEXT")
    private String previousTerms;

    @Column(name = "new_terms", nullable = false, columnDefinition = "TEXT")
    private String newTerms;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 30)
    private OfferAction action;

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

    public Offer getOffer() { return offer; }
    public void setOffer(Offer offer) { this.offer = offer; }

    public String getPreviousTerms() { return previousTerms; }
    public void setPreviousTerms(String previousTerms) { this.previousTerms = previousTerms; }

    public String getNewTerms() { return newTerms; }
    public void setNewTerms(String newTerms) { this.newTerms = newTerms; }

    public OfferAction getAction() { return action; }
    public void setAction(OfferAction action) { this.action = action; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
