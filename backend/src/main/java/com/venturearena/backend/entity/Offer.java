package com.venturearena.backend.entity;

import com.venturearena.backend.enums.OfferStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "offers", indexes = {
        @Index(name = "idx_offers_pitch", columnList = "pitch_id"),
        @Index(name = "idx_offers_investor", columnList = "investor_id"),
        @Index(name = "idx_offers_status", columnList = "status"),
        @Index(name = "idx_offers_parent", columnList = "parent_offer_id")
})
public class Offer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pitch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_offer_pitch"))
    private Pitch pitch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "investor_id", nullable = false, foreignKey = @ForeignKey(name = "fk_offer_investor"))
    private InvestorPersona investor;

    @Column(name = "investment_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal investmentAmount;

    @Column(name = "pre_money_valuation", nullable = false, precision = 19, scale = 2)
    private BigDecimal preMoneyValuation;

    @Column(name = "post_money_valuation", nullable = false, precision = 19, scale = 2)
    private BigDecimal postMoneyValuation;

    @Column(name = "equity_percentage", nullable = false, precision = 7, scale = 4)
    private BigDecimal equityPercentage;

    @Column(name = "royalty_percentage", precision = 7, scale = 4)
    private BigDecimal royaltyPercentage;

    @Column(name = "royalty_cap", precision = 19, scale = 2)
    private BigDecimal royaltyCap;

    @Column(name = "royalty_duration", length = 100)
    private String royaltyDuration;

    @Column(name = "deadline", nullable = false)
    private LocalDateTime deadline;

    @Column(name = "conditions", columnDefinition = "TEXT")
    private String conditions;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private OfferStatus status = OfferStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_offer_id", foreignKey = @ForeignKey(name = "fk_offer_parent"))
    private Offer parentOffer;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = OfferStatus.PENDING;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Pitch getPitch() { return pitch; }
    public void setPitch(Pitch pitch) { this.pitch = pitch; }

    public InvestorPersona getInvestor() { return investor; }
    public void setInvestor(InvestorPersona investor) { this.investor = investor; }

    public BigDecimal getInvestmentAmount() { return investmentAmount; }
    public void setInvestmentAmount(BigDecimal investmentAmount) { this.investmentAmount = investmentAmount; }

    public BigDecimal getPreMoneyValuation() { return preMoneyValuation; }
    public void setPreMoneyValuation(BigDecimal preMoneyValuation) { this.preMoneyValuation = preMoneyValuation; }

    public BigDecimal getPostMoneyValuation() { return postMoneyValuation; }
    public void setPostMoneyValuation(BigDecimal postMoneyValuation) { this.postMoneyValuation = postMoneyValuation; }

    public BigDecimal getEquityPercentage() { return equityPercentage; }
    public void setEquityPercentage(BigDecimal equityPercentage) { this.equityPercentage = equityPercentage; }

    public BigDecimal getRoyaltyPercentage() { return royaltyPercentage; }
    public void setRoyaltyPercentage(BigDecimal royaltyPercentage) { this.royaltyPercentage = royaltyPercentage; }

    public BigDecimal getRoyaltyCap() { return royaltyCap; }
    public void setRoyaltyCap(BigDecimal royaltyCap) { this.royaltyCap = royaltyCap; }

    public String getRoyaltyDuration() { return royaltyDuration; }
    public void setRoyaltyDuration(String royaltyDuration) { this.royaltyDuration = royaltyDuration; }

    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }

    public String getConditions() { return conditions; }
    public void setConditions(String conditions) { this.conditions = conditions; }

    public OfferStatus getStatus() { return status; }
    public void setStatus(OfferStatus status) { this.status = status; }

    public Offer getParentOffer() { return parentOffer; }
    public void setParentOffer(Offer parentOffer) { this.parentOffer = parentOffer; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
