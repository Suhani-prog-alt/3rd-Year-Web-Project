package com.venturearena.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "investor_assessments", indexes = {
        @Index(name = "idx_assessment_pitch", columnList = "pitch_id"),
        @Index(name = "idx_assessment_pitch_investor", columnList = "pitch_id, investor_id", unique = true)
})
public class InvestorAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pitch_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_pitch"))
    private Pitch pitch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "investor_id", nullable = false, foreignKey = @ForeignKey(name = "fk_assessment_investor"))
    private InvestorPersona investor;

    @Column(name = "business_score", precision = 5, scale = 2)
    private BigDecimal businessScore;

    @Column(name = "market_score", precision = 5, scale = 2)
    private BigDecimal marketScore;

    @Column(name = "financial_score", precision = 5, scale = 2)
    private BigDecimal financialScore;

    @Column(name = "technology_score", precision = 5, scale = 2)
    private BigDecimal technologyScore;

    @Column(name = "risk_score", precision = 5, scale = 2)
    private BigDecimal riskScore;

    @Column(name = "overall_score", precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Column(name = "strengths", columnDefinition = "TEXT")
    private String strengths;

    @Column(name = "weaknesses", columnDefinition = "TEXT")
    private String weaknesses;

    @Column(name = "private_feedback", columnDefinition = "TEXT")
    private String privateFeedback;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Pitch getPitch() { return pitch; }
    public void setPitch(Pitch pitch) { this.pitch = pitch; }

    public InvestorPersona getInvestor() { return investor; }
    public void setInvestor(InvestorPersona investor) { this.investor = investor; }

    public BigDecimal getBusinessScore() { return businessScore; }
    public void setBusinessScore(BigDecimal businessScore) { this.businessScore = businessScore; }

    public BigDecimal getMarketScore() { return marketScore; }
    public void setMarketScore(BigDecimal marketScore) { this.marketScore = marketScore; }

    public BigDecimal getFinancialScore() { return financialScore; }
    public void setFinancialScore(BigDecimal financialScore) { this.financialScore = financialScore; }

    public BigDecimal getTechnologyScore() { return technologyScore; }
    public void setTechnologyScore(BigDecimal technologyScore) { this.technologyScore = technologyScore; }

    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }

    public BigDecimal getOverallScore() { return overallScore; }
    public void setOverallScore(BigDecimal overallScore) { this.overallScore = overallScore; }

    public String getStrengths() { return strengths; }
    public void setStrengths(String strengths) { this.strengths = strengths; }

    public String getWeaknesses() { return weaknesses; }
    public void setWeaknesses(String weaknesses) { this.weaknesses = weaknesses; }

    public String getPrivateFeedback() { return privateFeedback; }
    public void setPrivateFeedback(String privateFeedback) { this.privateFeedback = privateFeedback; }
}
