package com.venturearena.backend.entity;

import com.venturearena.backend.enums.PitchState;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pitches", indexes = {
        @Index(name = "idx_pitches_startup_id", columnList = "startup_id"),
        @Index(name = "idx_pitches_status", columnList = "status")
})
public class Pitch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "startup_id", nullable = false, foreignKey = @ForeignKey(name = "fk_pitch_startup"))
    private Startup startup;

    @Column(name = "problem_statement", columnDefinition = "TEXT")
    private String problemStatement;

    @Column(name = "proposed_solution", columnDefinition = "TEXT")
    private String proposedSolution;

    @Column(name = "market_size", precision = 19, scale = 2)
    private BigDecimal marketSize;

    @Column(name = "revenue", precision = 19, scale = 2)
    private BigDecimal revenue;

    @Column(name = "funding_requirement", precision = 19, scale = 2)
    private BigDecimal fundingRequirement;

    @Column(name = "pre_money_valuation", precision = 19, scale = 2)
    private BigDecimal preMoneyValuation;

    @Column(name = "traction", columnDefinition = "TEXT")
    private String traction;

    @Column(name = "team_details", columnDefinition = "TEXT")
    private String teamDetails;

    @Column(name = "extracted_text", columnDefinition = "TEXT")
    private String extractedText;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PitchState status = PitchState.CREATED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
        if (this.status == null) {
            this.status = PitchState.CREATED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Startup getStartup() { return startup; }
    public void setStartup(Startup startup) { this.startup = startup; }

    public String getProblemStatement() { return problemStatement; }
    public void setProblemStatement(String problemStatement) { this.problemStatement = problemStatement; }

    public String getProposedSolution() { return proposedSolution; }
    public void setProposedSolution(String proposedSolution) { this.proposedSolution = proposedSolution; }

    public BigDecimal getMarketSize() { return marketSize; }
    public void setMarketSize(BigDecimal marketSize) { this.marketSize = marketSize; }

    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }

    public BigDecimal getFundingRequirement() { return fundingRequirement; }
    public void setFundingRequirement(BigDecimal fundingRequirement) { this.fundingRequirement = fundingRequirement; }

    public BigDecimal getPreMoneyValuation() { return preMoneyValuation; }
    public void setPreMoneyValuation(BigDecimal preMoneyValuation) { this.preMoneyValuation = preMoneyValuation; }

    public String getTraction() { return traction; }
    public void setTraction(String traction) { this.traction = traction; }

    public String getTeamDetails() { return teamDetails; }
    public void setTeamDetails(String teamDetails) { this.teamDetails = teamDetails; }

    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }

    public PitchState getStatus() { return status; }
    public void setStatus(PitchState status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
